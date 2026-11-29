package dev.sefiraat.netheopoiesis.listeners;

import com.xzavier0722.mc.plugin.slimefun4.storage.util.StorageCacheUtils;
import dev.sefiraat.netheopoiesis.Purification;
import dev.sefiraat.netheopoiesis.utils.ProtectionUtils;
import dev.sefiraat.netheopoiesis.utils.WorldUtils;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;

/**
 * The purpose of this listener is to allow players to place water buckets in the Nether
 * when above a purification threshold.
 * Todo - Remove particles if/when possible
 */
public class WaterPlaceListener implements Listener {

    public boolean isValidClick(@Nonnull PlayerInteractEvent event) {
        return event.getAction() == Action.RIGHT_CLICK_BLOCK;
    }

    public boolean isAllowedToPlaceWater(@Nonnull PlayerInteractEvent event) {
        return WorldUtils.inNether(event.getPlayer().getWorld())
            && Purification.getValue(event.getClickedBlock().getChunk()) >= Purification.PLACE_WATER;
    }

    // HIGH + ignoreCancelled: let protection plugins (BentoBox etc.) handle the interaction first
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWaterPlace(@Nonnull PlayerInteractEvent event) {
        final Player player = event.getPlayer();
        final Block clickedBlock = event.getClickedBlock();
        final ItemStack item = event.getItem();
        if (clickedBlock == null
            || item == null
            || event.getHand() != EquipmentSlot.HAND
            || item.getType() != Material.WATER_BUCKET
            || event.useInteractedBlock() == Event.Result.DENY
            || event.useItemInHand() == Event.Result.DENY
            || !isValidClick(event)
            || !isAllowedToPlaceWater(event)
        ) {
            return;
        }

        final BlockData blockData = clickedBlock.getBlockData();

        // Never touch Slimefun blocks, and do not hijack right clicks on interactable,
        // non-waterloggable blocks (anvils, crafting tables, GUIs ...) unless sneaking
        if (StorageCacheUtils.hasBlock(clickedBlock.getLocation())
            || (!(blockData instanceof Waterlogged)
                && clickedBlock.getType().isInteractable()
                && !player.isSneaking())
        ) {
            return;
        }

        if (blockData instanceof Waterlogged waterlogged
            && !waterlogged.isWaterlogged()
            && !player.isSneaking()
        ) {
            if (!ProtectionUtils.hasPermission(player, clickedBlock, Interaction.PLACE_BLOCK)) {
                return;
            }
            event.setCancelled(true);
            waterlogged.setWaterlogged(true);
            clickedBlock.setBlockData(waterlogged, true);
        } else {
            final Block target = clickedBlock.getRelative(event.getBlockFace());
            if (!(target.isEmpty() || target.isLiquid())
                || StorageCacheUtils.hasBlock(target.getLocation())
                || !ProtectionUtils.hasPermission(player, target, Interaction.PLACE_BLOCK)
            ) {
                return;
            }
            event.setCancelled(true);
            target.setType(Material.WATER);
        }

        if (player.getGameMode() != GameMode.CREATIVE) {
            item.setType(Material.BUCKET);
        }
    }
}
