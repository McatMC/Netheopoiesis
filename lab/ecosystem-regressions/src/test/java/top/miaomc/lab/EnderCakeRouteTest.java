package top.miaomc.lab;

import static org.junit.jupiter.api.Assertions.*;

import dev.sefiraat.netheopoiesis.Purification;
import dev.sefiraat.netheopoiesis.implementation.tools.EnderCake;
import io.github.thebusybiscuit.slimefun4.api.items.*;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.handlers.*;
import io.github.thebusybiscuit.slimefun4.libraries.dough.blocks.ChunkPosition;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Cake;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** The core handoff is a controllable future. Actual route orchestration is tested in MSC ResTravelTest. */
class EnderCakeRouteTest extends EcosystemEnvironment {
    TestCake cake() {
        var cake=new TestCake(group(),stack("NPS_ENDER_CAKE",Material.CAKE));cake.register(plugin);server.setAllowEnd(true);return cake;
    }
    Block place(EnderCake cake,int bites) {
        var block=block(8,64,8,Material.CAKE);var data=(Cake)block.getBlockData();data.setBites(bites);block.setBlockData(data);
        storage.record(block.getLocation(),cake.getId());Purification.getInstance().getChunkValues().put(new ChunkPosition(block.getChunk()),1500);return block;
    }
    void use(EnderCake cake,Block block) {
        var event=click(block,new ItemStack(Material.AIR));cake.callItemHandler(BlockUseHandler.class,h->h.onRightClick(event));
        assertEquals(Event.Result.DENY,event.useBlock());assertEquals(Event.Result.DENY,event.useItem());
    }
    int bites(Block block) {return ((Cake)block.getBlockData()).getBites();}
    @Test void rejectedCoreEntryKeepsCakeAndNeverBuildsPlatform() {
        var cake=cake();var block=place(cake,0);var end=server.addSimpleWorld("unrelated_end");end.setEnvironment(World.Environment.THE_END);end.getBlockAt(100,48,0).setType(Material.DIAMOND_BLOCK);
        use(cake,block);cake.future.complete(false);assertEquals(0,bites(block));assertEquals(Material.DIAMOND_BLOCK,end.getBlockAt(100,48,0).getType());assertSame(world,player.getWorld());
    }
    @Test void successfulReceiptConsumesExactlyOneBite() {
        var cake=cake();var block=place(cake,2);use(cake,block);assertEquals(2,bites(block));assertTrue(cake.ready.getAsBoolean());
        cake.future.complete(true);assertEquals(3,bites(block));assertNotNull(storage.getBlockDataController().getBlockData(block.getLocation()));
    }
    @Test void finalBiteClearsBothBlockAndStoredId() {
        var cake=cake();var block=place(cake,6);use(cake,block);cake.future.complete(true);
        assertEquals(Material.AIR,block.getType());assertNull(storage.getBlockDataController().getBlockData(block.getLocation()));
    }
    @Test void duplicateClickAndBreakWhilePendingCannotSpendOneBiteTwice() {
        var cake=cake();var block=place(cake,5);use(cake,block);use(cake,block);assertEquals(1,cake.calls);
        var breaking=new BlockBreakEvent(block,player);cake.callItemHandler(BlockBreakHandler.class,h->h.onPlayerBreak(breaking,new ItemStack(Material.AIR),new ArrayList<>()));assertTrue(breaking.isCancelled());
        cake.future.complete(true);assertEquals(6,bites(block));var after=new BlockBreakEvent(block,player);
        cake.callItemHandler(BlockBreakHandler.class,h->h.onPlayerBreak(after,new ItemStack(Material.AIR),new ArrayList<>()));assertFalse(after.isCancelled());
    }
    @Test void failedFutureReleasesReservationAndKeepsBite() {
        var cake=cake();var block=place(cake,0);use(cake,block);cake.future.completeExceptionally(new IllegalStateException("teleport cancelled"));
        assertEquals(0,bites(block));cake.future=new CompletableFuture<>();use(cake,block);assertEquals(2,cake.calls);
    }
    @Test void changedCakeFailsPreTeleportGuardWithoutConsumingReplacement() {
        var cake=cake();var block=place(cake,0);use(cake,block);block.setType(Material.CHEST);
        assertFalse(cake.ready.getAsBoolean());cake.future.complete(false);assertEquals(Material.CHEST,block.getType());
    }
    @Test void lostPermissionOrPurificationFailsPreTeleportGuard() {
        var cake=cake();var block=place(cake,0);use(cake,block);permission=(at,action)->false;assertFalse(cake.ready.getAsBoolean());
        permission=(at,action)->true;Purification.getInstance().getChunkValues().put(new ChunkPosition(block.getChunk()),1499);assertFalse(cake.ready.getAsBoolean());
        cake.future.complete(false);assertEquals(0,bites(block));
    }
    @Test void tooLittlePurificationDoesNotRequestTravel() {
        var cake=cake();var block=place(cake,0);Purification.getInstance().getChunkValues().put(new ChunkPosition(block.getChunk()),1499);
        use(cake,block);assertEquals(0,cake.calls);assertEquals(0,bites(block));
    }
    @Test void missingCoreFailsClosedAndKeepsCake() {
        var cake=new EnderCake(group(),stack("NPS_ENDER_CAKE",Material.CAKE),RecipeType.ENHANCED_CRAFTING_TABLE,new ItemStack[9]);cake.register(plugin);server.setAllowEnd(true);var block=place(cake,0);
        use(cake,block);assertEquals(0,bites(block));assertTrue(player.nextMessage().contains("资源世界服务未开启"));
    }
    static class TestCake extends EnderCake {
        CompletableFuture<Boolean> future=new CompletableFuture<>();BooleanSupplier ready;int calls;
        TestCake(ItemGroup group,SlimefunItemStack item) {super(group,item,RecipeType.ENHANCED_CRAFTING_TABLE,new ItemStack[9]);}
        @Override protected CompletableFuture<Boolean> beginTravel(Player player,BooleanSupplier ready) {this.ready=ready;calls++;return future;}
    }
}
