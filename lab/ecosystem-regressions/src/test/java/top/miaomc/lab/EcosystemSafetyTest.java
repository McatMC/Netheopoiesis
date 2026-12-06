package top.miaomc.lab;

import static org.junit.jupiter.api.Assertions.*;

import dev.sefiraat.netheopoiesis.Purification;
import dev.sefiraat.netheopoiesis.Registry;
import dev.sefiraat.netheopoiesis.api.items.*;
import dev.sefiraat.netheopoiesis.api.plant.*;
import dev.sefiraat.netheopoiesis.implementation.Stacks;
import dev.sefiraat.netheopoiesis.implementation.blocks.NetherBeacon;
import dev.sefiraat.netheopoiesis.implementation.tasks.UpdateCruxTask;
import dev.sefiraat.netheopoiesis.implementation.tools.Analyser;
import dev.sefiraat.netheopoiesis.implementation.tools.HarvestingTool;
import dev.sefiraat.netheopoiesis.listeners.*;
import dev.sefiraat.netheopoiesis.utils.Keys;
import io.github.thebusybiscuit.slimefun4.api.items.*;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.handlers.*;
import io.github.thebusybiscuit.slimefun4.implementation.SlimefunItems;
import io.github.thebusybiscuit.slimefun4.libraries.dough.blocks.ChunkPosition;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import me.schntgaispock.wildernether.slimefun.items.NetherComposter;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.entity.Item;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EcosystemSafetyTest extends EcosystemEnvironment {
    SlimefunItem register(SlimefunItemStack stack) {
        var item=new SlimefunItem(group(),stack,RecipeType.ENHANCED_CRAFTING_TABLE,new ItemStack[9]);item.register(plugin);return item;
    }
    void onDrop(java.util.function.Consumer<ItemSpawnEvent> action) {
        server.getPluginManager().registerEvents(new Listener(){@EventHandler public void drop(ItemSpawnEvent e){action.accept(e);}},plugin);
    }
    void chunkValue(Block block,int value) {
        Purification.getInstance().getChunkValues().put(new ChunkPosition(block.getChunk()),value);
    }

    @Test void higherPriorityProtectionCancellationPreventsBonusSeedDrop() {
        var block=block(8,64,8,Material.SOUL_SOIL);
        DropListener.getDropMap().put(Material.SOUL_SOIL,new DropListener.BlockDrop(new ItemStack(Material.DIAMOND),Material.SOUL_SOIL,1));
        server.getPluginManager().registerEvents(new DropListener(),plugin);
        server.getPluginManager().registerEvents(new Listener(){@EventHandler(priority=EventPriority.HIGHEST) public void stop(BlockBreakEvent e){e.setCancelled(true);}},plugin);
        server.getPluginManager().callEvent(new BlockBreakEvent(block,player));assertEquals(0,drops());
    }
    @Test void successfulVanillaBreakStillGetsConfiguredBonusDrop() {
        var block=block(8,64,8,Material.SOUL_SOIL);
        DropListener.getDropMap().put(Material.SOUL_SOIL,new DropListener.BlockDrop(new ItemStack(Material.DIAMOND),Material.SOUL_SOIL,1));
        server.getPluginManager().registerEvents(new DropListener(),plugin);
        server.getPluginManager().callEvent(new BlockBreakEvent(block,player));assertEquals(1,drops());
    }

    Item crystal(int count) {
        register(Stacks.CRYSTALLINE_SEED);
        var at=block(8,64,8,Material.LAVA).getLocation().add(.5,.5,.5);
        var stack=Stacks.CRYSTALLINE_SEED.clone();stack.setAmount(count);
        var meta=stack.getItemMeta();meta.getPersistentDataContainer().set(new NamespacedKey(plugin,"marker"),PersistentDataType.STRING,"same-stack");stack.setItemMeta(meta);
        // ItemMock has no thrower implementation; supply only that Bukkit metadata field.
        var item=new ThrownItem(server,UUID.randomUUID(),stack);server.registerEntity(item);item.teleport(at);
        item.setThrower(player.getUniqueId());item.setFireTicks(100);return item;
    }
    EntityDamageEvent damage(Item item) { return new EntityDamageEvent(item,EntityDamageEvent.DamageCause.LAVA,1); }
    static class ThrownItem extends org.mockbukkit.mockbukkit.entity.ItemMock {
        private UUID thrower;
        ThrownItem(org.mockbukkit.mockbukkit.ServerMock server,UUID id,ItemStack item) { super(server,id,item); }
        @Override public UUID getThrower() { return thrower; }
        @Override public void setThrower(UUID value) { thrower=value; }
    }
    @ParameterizedTest @ValueSource(ints={1,2,64}) void crystallineLavaConvertsOneSeedAndPreservesRemainingStack(int count) {
        var item=crystal(count);var id=item.getUniqueId();var event=damage(item);
        new CrystallineSeedListener().onSeedEntersLava(event);
        assertTrue(event.isCancelled());assertEquals(Stacks.CRYSTALLINE_CRUX.getType(),world.getBlockAt(8,64,8).getType());
        var data=storage.getBlockDataController().getBlockData(world.getBlockAt(8,64,8).getLocation());
        assertEquals("15",data.getData(Keys.CRYSTALLINE_STEPS_REMAINING));assertEquals(player.getUniqueId().toString(),data.getData(Keys.BLOCK_OWNER));
        if(count==1) assertFalse(item.isValid());
        else { assertTrue(item.isValid());assertEquals(id,item.getUniqueId());assertEquals(count-1,item.getItemStack().getAmount());assertEquals(0,item.getFireTicks());
            assertEquals("same-stack",item.getItemStack().getItemMeta().getPersistentDataContainer().get(new NamespacedKey(plugin,"marker"),PersistentDataType.STRING)); }
    }
    @Test void previouslyCancelledLavaDamageIsNeverReopenedOrConsumed() {
        var item=crystal(12);permission=(at,action)->false;
        server.getPluginManager().registerEvents(new CrystallineSeedListener(),plugin);
        var event=damage(item);event.setCancelled(true);server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());assertEquals(12,item.getItemStack().getAmount());assertEquals(Material.LAVA,world.getBlockAt(8,64,8).getType());
    }
    @Test void deniedLavaPlacementDoesNotCreateCrux() {
        var item=crystal(12);permission=(at,action)->false;var event=damage(item);
        new CrystallineSeedListener().onSeedEntersLava(event);assertFalse(event.isCancelled());assertEquals(12,item.getItemStack().getAmount());assertEquals(Material.LAVA,world.getBlockAt(8,64,8).getType());
    }
    @Test void cancelledLavaDamageWithAllowedOwnerDoesNotConsumeSeed() {
        var item=crystal(2);server.getPluginManager().registerEvents(new CrystallineSeedListener(),plugin);
        var event=damage(item);event.setCancelled(true);server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());assertEquals(2,item.getItemStack().getAmount());assertEquals(Material.LAVA,world.getBlockAt(8,64,8).getType());
    }

    UpdateCruxTask conversion(Block block,AtomicBoolean permission,AtomicBoolean callback) {
        return new UpdateCruxTask(block,Stacks.PURIFIED_NETHERRACK,-1,player.getUniqueId(),permission::get,()->callback.set(true));
    }
    void execute(UpdateCruxTask task) {task.runTaskTimer(plugin,1,20);server.getScheduler().performTicks(1);}
    @Test void delayedCruxConversionPreservesInterveningChestAndContents() {
        var block=block(8,64,8,Material.NETHERRACK);var callback=new AtomicBoolean();var task=conversion(block,new AtomicBoolean(true),callback);
        block.setType(Material.CHEST);var inventory=((org.bukkit.inventory.InventoryHolder)block.getState()).getInventory();inventory.setItem(0,new ItemStack(Material.DIAMOND,17));
        execute(task);assertEquals(Material.CHEST,block.getType());assertEquals(17,inventory.getItem(0).getAmount());assertFalse(callback.get());
    }
    @Test void delayedCruxConversionDoesNotOverwriteNewSlimefunRecordWithSameMaterial() {
        var block=block(8,64,8,Material.NETHERRACK);var task=conversion(block,new AtomicBoolean(true),new AtomicBoolean());
        var replacement=storage.record(block.getLocation(),"OTHER_MACHINE");execute(task);
        assertSame(replacement,storage.getBlockDataController().getBlockData(block.getLocation()));assertEquals(Material.NETHERRACK,block.getType());
    }
    @Test void deniedDelayedConversionPreservesOriginalRecordAndPurification() {
        var block=block(8,64,8,Material.MYCELIUM);var original=storage.record(block.getLocation(),"ORIGINAL_CRUX");Purification.addValue(block,1);
        var permit=new AtomicBoolean(true);var callback=new AtomicBoolean();var task=conversion(block,permit,callback);permit.set(false);execute(task);
        assertSame(original,storage.getBlockDataController().getBlockData(block.getLocation()));assertEquals(1,Purification.getValue(block));assertFalse(callback.get());
    }
    @Test void unchangedCruxCommitsOnceAndRunsBiomeCallbackAfterReplacement() {
        var block=block(8,64,8,Material.MYCELIUM);storage.record(block.getLocation(),"ORIGINAL_CRUX");Purification.addValue(block,1);
        var callback=new AtomicBoolean();var task=conversion(block,new AtomicBoolean(true),callback);execute(task);
        assertEquals(Stacks.PURIFIED_NETHERRACK.getType(),block.getType());assertEquals(Stacks.PURIFIED_NETHERRACK.getItemId(),storage.getBlockDataController().getBlockData(block.getLocation()).getSfId());
        assertTrue(callback.get());assertEquals(0,Purification.getValue(block));server.getScheduler().performTicks(21);
        assertEquals(Stacks.PURIFIED_NETHERRACK.getItemId(),storage.getBlockDataController().getBlockData(block.getLocation()).getSfId());
    }

    NetherSeed seed(String id) {
        var seed=new DoNothingSeed(stack(id,Material.PLAYER_HEAD));seed.setGrowth(new Growth(GrowthStages.VINEY_BLUE,Placements.ALL,1,1));seed.register(plugin);return seed;
    }
    @Test void breedingPlacementDeniedLeavesAirAndNoRecord() throws Exception {
        var seed=seed("TEST_MOTHER");var mother=block(8,64,8,Material.PLAYER_HEAD);seed.addOwner(mother.getLocation(),player.getUniqueId());
        var target=block(9,64,8,Material.AIR);permission=(at,action)->action!=Interaction.PLACE_BLOCK;
        var result=call(seed,NetherSeed.class,"trySetChildSeed",new Class[]{Location.class,Block.class,NetherSeed.class},mother.getLocation(),target,seed);
        assertEquals(Boolean.FALSE,result);assertEquals(Material.AIR,target.getType());assertNull(storage.getBlockDataController().getBlockData(target.getLocation()));
    }
    @Test void breedingDoesNotOverwriteExistingAirBackedRecord() throws Exception {
        var seed=seed("TEST_MOTHER");var mother=block(8,64,8,Material.PLAYER_HEAD);seed.addOwner(mother.getLocation(),player.getUniqueId());
        var target=block(9,64,8,Material.AIR);var old=storage.record(target.getLocation(),"EXISTING");
        assertEquals(false,call(seed,NetherSeed.class,"trySetChildSeed",new Class[]{Location.class,Block.class,NetherSeed.class},mother.getLocation(),target,seed));
        assertSame(old,storage.getBlockDataController().getBlockData(target.getLocation()));
    }
    @Test void blockedFirstBreedingDirectionDoesNotHideLaterValidPair() throws Exception {
        var seed=seed("TEST_MOTHER");var mate=seed("TEST_MATE");seed.addBreedingPair(seed.getId(),mate.getId(),0,1);Registry.getInstance().addPlant(seed);
        var mother=block(8,64,8,Material.PLAYER_HEAD);seed.addOwner(mother.getLocation(),player.getUniqueId());storage.record(mother.getLocation(),seed.getId());
        var faces=NetherSeed.class.getDeclaredField("BREEDING_DIRECTIONS");faces.setAccessible(true);
        var directions=new ArrayList<>((Set<BlockFace>)faces.get(null));
        for(var face:directions)mother.getRelative(face).setType(Material.STONE);
        var face=directions.get(directions.size()-1);var target=mother.getRelative(face);target.setType(Material.AIR);var other=target.getRelative(face);other.setType(Material.PLAYER_HEAD);storage.record(other.getLocation(),mate.getId());
        call(seed,NetherSeed.class,"tryBreed",new Class[]{Block.class,NetherSeed.class},mother,seed);
        assertEquals(Material.PLAYER_HEAD,target.getType());assertEquals(seed.getId(),storage.getBlockDataController().getBlockData(target.getLocation()).getSfId());
    }

    BeaconSiphoningBlock siphon() {
        var item=new BeaconSiphoningBlock(group(),stack("TEST_SIPHON",Material.QUARTZ_BLOCK),RecipeType.ENHANCED_CRAFTING_TABLE,new ItemStack[9],1,10,1);item.register(plugin);return item;
    }
    boolean tick(BeaconSiphoningBlock siphon,Block block) throws Exception {
        field(BeaconSiphoningBlock.class,"currentTick",siphon,5);
        return (boolean)call(siphon,BeaconSiphoningBlock.class,"onTick",new Class[]{Block.class,SlimefunItem.class,com.xzavier0722.mc.plugin.slimefun4.storage.controller.SlimefunBlockData.class},block,siphon,storage.getBlockDataController().getBlockData(block.getLocation()));
    }
    @Test void purificationFailureClearsPreviousSiphonPowerAndDrain() throws Exception {
        var siphon=siphon();var block=block(8,64,8,Material.QUARTZ_BLOCK);storage.record(block.getLocation(),siphon.getId());chunkValue(block,100);
        assertTrue(tick(siphon,block));assertEquals(1,siphon.getCurrentPower(block));assertEquals(-10,Purification.getValue(block));
        chunkValue(block,0);assertFalse(tick(siphon,block));assertEquals(0,siphon.getCurrentPower(block));assertEquals(0,Purification.getValue(block));
    }
    @Test void breakingSiphonRemovesItsPurificationDrain() {
        var siphon=siphon();var block=block(8,64,8,Material.QUARTZ_BLOCK);Purification.negateValue(block,10);BeaconSiphoningBlock.setPowerToMap(block.getLocation(),25);
        siphon.callItemHandler(BlockBreakHandler.class,h->h.onPlayerBreak(new BlockBreakEvent(block,player),new ItemStack(Material.AIR),new ArrayList<>()));
        assertEquals(0,Purification.getValue(block));assertEquals(0,siphon.getCurrentPower(block));
    }
    @Test void beaconChecksCeilingBlockPermissionInsteadOfAirUnderIt() throws Exception {
        var beacon=new NetherBeacon(group(),stack("TEST_BEACON",Material.BEACON),RecipeType.ENHANCED_CRAFTING_TABLE,new ItemStack[9],0,20,1);beacon.register(plugin);
        var block=block(8,64,8,Material.BEACON);storage.record(block.getLocation(),beacon.getId());beacon.addOwner(block.getLocation(),player.getUniqueId());chunkValue(block,1000);
        for(int x=7;x<=9;x++)for(int z=7;z<=9;z++)block(x,127,z,Material.BEDROCK);
        permission=(at,action)->at.getBlockY()!=127;field(BeaconSiphoningBlock.class,"currentTick",beacon,5);
        call(beacon,NetherBeacon.class,"onTick",new Class[]{Block.class,SlimefunItem.class,com.xzavier0722.mc.plugin.slimefun4.storage.controller.SlimefunBlockData.class},block,beacon,storage.getBlockDataController().getBlockData(block.getLocation()));
        for(int x=7;x<=9;x++)for(int z=7;z<=9;z++)assertEquals(Material.BEDROCK,world.getBlockAt(x,127,z).getType());
    }

    NetherComposter composter() {
        register(stack("BLAZESPROUT",Material.RED_DYE));var item=new NetherComposter(group(),stack("TEST_COMPOSTER",Material.COMPOSTER),RecipeType.ENHANCED_CRAFTING_TABLE,new ItemStack[9]);item.register(plugin);return item;
    }
    void compost(NetherComposter composter,int amount) {
        var block=block(8,64,8,Material.COMPOSTER);var material=SlimefunItem.getById("BLAZESPROUT").getItem().clone();material.setAmount(amount);
        var event=click(block,material);composter.callItemHandler(BlockUseHandler.class,h->h.onRightClick(event));
    }
    @Test void cancelledCompostDropKeepsAllBlazesprouts() {
        var item=composter();onDrop(e->e.setCancelled(true));compost(item,7);assertEquals(7,player.getInventory().getItemInMainHand().getAmount());assertEquals(0,drops());
    }
    @Test void compostOutputRemovedByOtherListenerKeepsInput() {
        var item=composter();onDrop(e->e.getEntity().remove());compost(item,7);assertEquals(7,player.getInventory().getItemInMainHand().getAmount());assertEquals(0,drops());
    }
    @Test void deniedComposterInteractionKeepsInputAndDropsNothing() {
        var item=composter();permission=(at,action)->false;compost(item,7);assertEquals(7,player.getInventory().getItemInMainHand().getAmount());assertEquals(0,drops());
    }
    @Test void successfulComposterConsumesOneAndDropsOneBonemeal() {
        var item=composter();compost(item,7);assertEquals(6,player.getInventory().getItemInMainHand().getAmount());assertEquals(1,drops());
        var output=(Item)world.getEntities().stream().filter(Item.class::isInstance).findFirst().orElseThrow();assertEquals(1,output.getItemStack().getAmount());assertTrue(output.getItemStack().isSimilar(SlimefunItems.INFERNAL_BONEMEAL));
    }
    @Test void replacingHeldItemDuringCompostCallbackDoesNotDeliverFreeOutput() {
        var item=composter();onDrop(e->player.getInventory().setItemInMainHand(new ItemStack(Material.DIAMOND,3)));compost(item,7);
        assertEquals(Material.DIAMOND,player.getInventory().getItemInMainHand().getType());assertEquals(3,player.getInventory().getItemInMainHand().getAmount());assertEquals(0,drops());
    }

    @Test void cancelledHarvestPreservesMaturePlantAndToolUses() {
        var seed=new HarvestableSeed(stack("TEST_HARVEST",Material.PLAYER_HEAD));seed.setHarvestingResult(new ItemStack(Material.APPLE));seed.setGrowth(new Growth(GrowthStages.VINEY_BLUE,Placements.ALL,1,1));seed.register(plugin);
        var block=block(8,64,8,Material.PLAYER_HEAD);var data=storage.record(block.getLocation(),seed.getId());data.setData(Keys.SEED_GROWTH_STAGE,"6");
        var tool=new HarvestingTool(group(),stack("TEST_TOOL",Material.STICK),RecipeType.ENHANCED_CRAFTING_TABLE,new ItemStack[9],25);tool.register(plugin);
        var event=click(block,tool.getItem().clone());var before=event.getItem().clone();onDrop(e->e.setCancelled(true));tool.getItemHandler().onRightClick(event);
        assertEquals("6",data.getData(Keys.SEED_GROWTH_STAGE));assertEquals(before,event.getItem());assertEquals(0,drops());
    }
    @ParameterizedTest @ValueSource(strings={"", "invalid-owner"}) void analyserHandlesMissingOrInvalidOwner(String owner) {
        var seed=seed("TEST_ANALYSE");var block=block(8,64,8,Material.PLAYER_HEAD);var data=storage.record(block.getLocation(),seed.getId());data.setData(Keys.SEED_GROWTH_STAGE,"2");if(!owner.isEmpty())data.setData(Keys.BLOCK_OWNER,owner);
        var analyser=new Analyser(group(),stack("TEST_ANALYSER",Material.COMPASS),RecipeType.ENHANCED_CRAFTING_TABLE,new ItemStack[9],Set.of(Analyser.AnalyserType.SEED));analyser.register(plugin);
        assertDoesNotThrow(()->analyser.callItemHandler(ItemUseHandler.class,h->h.onRightClick(click(block,analyser.getItem().clone()))));
        assertTrue(player.nextMessage().contains("种子类型"));assertTrue(player.nextMessage().contains("生长阶段"));assertTrue(player.nextMessage().contains("未知"));
    }
}
