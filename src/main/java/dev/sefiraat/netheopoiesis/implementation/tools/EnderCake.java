package dev.sefiraat.netheopoiesis.implementation.tools;

import dev.sefiraat.netheopoiesis.Purification;
import dev.sefiraat.netheopoiesis.integrations.MiaoSkyCoreBridge;
import dev.sefiraat.netheopoiesis.utils.ParticleUtils;
import dev.sefiraat.netheopoiesis.utils.ProtectionUtils;
import dev.sefiraat.netheopoiesis.utils.WorldUtils;
import io.github.thebusybiscuit.slimefun4.api.events.PlayerRightClickEvent;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.api.recipes.RecipeType;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockUseHandler;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockBreakHandler;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import me.mrCookieSlime.CSCoreLibPlugin.Configuration.Config;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Cake;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import java.util.Optional;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;

/**
 * The EnderCake will teleport a player to the end when right-clicked (assuming the purification level
 * is high enough)
 */
public class EnderCake extends SlimefunItem {
    private final Set<Location> pending = new HashSet<>();

    public EnderCake(ItemGroup itemGroup, SlimefunItemStack item, RecipeType recipeType, ItemStack[] recipe) {
        super(itemGroup, item, recipeType, recipe);
    }

    @Override
    public void preRegister() {
        addItemHandler(
            (BlockUseHandler) this::onCakeEat,
            new BlockBreakHandler(false, false) {
                @Override
                public void onPlayerBreak(BlockBreakEvent event, ItemStack item, List<ItemStack> drops) {
                    if (pending.contains(event.getBlock().getLocation())) {
                        event.setCancelled(true);
                        event.getPlayer().sendMessage("§e末影蛋糕正在传送玩家，请稍候。");
                    }
                }
            },
            new BlockTicker() {
                @Override
                public boolean isSynchronized() {
                    return false;
                }

                @Override
                public void tick(Block block, SlimefunItem slimefunItem, Config config) {
                    final Location location = block.getLocation().clone().add(0.5, 0.5, 0.5);
                    final Particle.DustOptions dustOptions = new Particle.DustOptions(Color.PURPLE, 1f);
                    ParticleUtils.randomSpread(location, 1, 4, dustOptions);
                }
            }
        );
    }

    private void onCakeEat(@Nonnull PlayerRightClickEvent event) {
        // Vanilla eating must never consume a bite on a rejected or cancelled journey.
        event.cancel();
        final Player player = event.getPlayer();
        final Optional<Block> clickedBlock = event.getClickedBlock();

        if (!WorldUtils.inNether(player.getWorld()) || clickedBlock.isEmpty()) {
            return;
        }

        final Block block = clickedBlock.get();
        if (!isCake(block) || !Bukkit.getAllowEnd()
            || !ProtectionUtils.hasPermission(player, block, Interaction.INTERACT_BLOCK)) {
            return;
        }
        if (Purification.getValue(player.getLocation().getChunk()) < Purification.ENDER_CAKE) {
            player.sendMessage("§e当前区块需要达到 1500 净化值才能使用末影蛋糕。");
            return;
        }
        final Location location = block.getLocation();
        if (!pending.add(location)) {
            player.sendMessage("§e末影蛋糕正在传送玩家，请稍候。");
            return;
        }
        final int bites = ((Cake) block.getBlockData()).getBites();
        beginTravel(player, () -> isCake(block)
            && ((Cake) block.getBlockData()).getBites() == bites
            && player.getWorld().equals(block.getWorld())
            && player.getLocation().distanceSquared(location) <= 64
            && Purification.getValue(player.getLocation().getChunk()) >= Purification.ENDER_CAKE
            && ProtectionUtils.hasPermission(player, block, Interaction.INTERACT_BLOCK)
        ).whenComplete((success, error) -> {
            pending.remove(location);
            if (error != null || !Boolean.TRUE.equals(success) || !isCake(block)) return;
            final Cake cake = (Cake) block.getBlockData();
            if (cake.getBites() != bites) return;
            if (bites == cake.getMaximumBites()) {
                BlockStorage.clearBlockInfo(block);
                block.setType(Material.AIR);
            } else {
                cake.setBites(bites + 1);
                block.setBlockData(cake);
            }
        });
    }

    private boolean isCake(Block block) {
        return block.getType() == Material.CAKE && getId().equals(BlockStorage.checkID(block));
    }

    protected CompletableFuture<Boolean> beginTravel(Player player, BooleanSupplier ready) {
        if (Bukkit.getPluginManager().isPluginEnabled("MiaoSkyCore")) {
            try {
                return MiaoSkyCoreBridge.goEnd(player, ready);
            } catch (LinkageError error) {
                // A previous core version cannot safely report whether a consumable journey succeeded.
                player.sendMessage("§c资源世界服务版本不兼容，末影蛋糕未消耗，请联系管理员。");
                return CompletableFuture.completedFuture(false);
            }
        }
        player.sendMessage("§c资源世界服务未开启，末影蛋糕未消耗。");
        return CompletableFuture.completedFuture(false);
    }
}
