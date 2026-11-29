package dev.sefiraat.netheopoiesis.implementation.flora;

import dev.sefiraat.netheopoiesis.api.items.NetherSeed;
import io.github.thebusybiscuit.slimefun4.api.events.PlayerRightClickEvent;
import dev.sefiraat.netheopoiesis.utils.ProtectionUtils;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import java.util.Map;
import java.util.Optional;

/**
 * This custom implementation of NetherSeed is used to allow a Right-click interaction to fill a bucket.
 * Todo - If we need more BlockUseHandlers, create a new extendable class with a PlayerRightClick consumer?
 */
public class WetSeed extends NetherSeed {

    public WetSeed(@Nonnull SlimefunItemStack item) {
        super(item);
    }

    @Override
    protected void onBlockUse(@Nonnull PlayerRightClickEvent event) {
        final ItemStack heldStack = event.getPlayer().getInventory().getItemInMainHand();

        if (heldStack.getType() != Material.BUCKET) {
            // We need an empty bucket
            return;
        }

        final Optional<Block> blockOptional = event.getClickedBlock();
        if (blockOptional.isEmpty()) {
            // No block, shouldn't be possible but can't process the event
            return;
        }

        final Block block = blockOptional.get();
        final Player player = event.getPlayer();
        if (!ProtectionUtils.hasPermission(player, block, Interaction.INTERACT_BLOCK)) {
            return;
        }
        if (isMature(block)) {
            updateGrowthStage(block, 1);
            if (heldStack.getAmount() > 1) {
                // Do not turn a whole stack of buckets into a stack of water buckets
                heldStack.setAmount(heldStack.getAmount() - 1);
                final Map<Integer, ItemStack> leftover = player.getInventory().addItem(new ItemStack(Material.WATER_BUCKET));
                leftover.values().forEach(stack -> player.getWorld().dropItemNaturally(player.getLocation(), stack));
            } else {
                heldStack.setType(Material.WATER_BUCKET);
            }
        }
    }

    @Override
    protected boolean validateSeed() {
        return true;
    }
}
