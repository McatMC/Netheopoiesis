package dev.sefiraat.netheopoiesis.implementation.flora;

import com.xzavier0722.mc.plugin.slimefun4.storage.controller.SlimefunBlockData;
import com.xzavier0722.mc.plugin.slimefun4.storage.util.StorageCacheUtils;
import dev.sefiraat.netheopoiesis.Netheopoiesis;
import dev.sefiraat.netheopoiesis.Purification;
import dev.sefiraat.netheopoiesis.api.items.NetherCrux;
import dev.sefiraat.netheopoiesis.implementation.Stacks;
import dev.sefiraat.netheopoiesis.implementation.tasks.UpdateCruxTask;
import dev.sefiraat.netheopoiesis.utils.Keys;
import dev.sefiraat.netheopoiesis.utils.ProtectionUtils;
import dev.sefiraat.netheopoiesis.utils.WorldUtils;
import io.github.thebusybiscuit.slimefun4.api.items.ItemGroup;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.core.handlers.BlockBreakHandler;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import me.mrCookieSlime.Slimefun.Objects.handlers.BlockTicker;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The CrystallineCrux starts from a plant spreading on to lava. After which is slowly spreads out
 * over nearby lava. When there is no lava adjacent, then it will turn to water
 */
public class CrystallineCrux extends NetherCrux {

    public static final int STEPS = 15;

    private static final Set<Material> VALID_MATERIALS = Set.of(
        Material.LAVA,
        Material.COBBLESTONE,
        Material.OBSIDIAN,
        Material.STONE
    );

    private static final Set<BlockFace> VALID_FACES = Set.of(
        BlockFace.DOWN,
        BlockFace.NORTH,
        BlockFace.SOUTH,
        BlockFace.EAST,
        BlockFace.WEST
    );

    public CrystallineCrux(@Nonnull ItemGroup itemGroup, @Nonnull SlimefunItemStack item, int purificationValue) {
        super(itemGroup, item, purificationValue);
    }

    @Override
    public void preRegister() {
        addItemHandler(
            new BlockBreakHandler(false, true) {
                @Override
                @ParametersAreNonnullByDefault
                public void onPlayerBreak(BlockBreakEvent event, ItemStack item, List<ItemStack> drops) {
                    // We do not want crux' to be able to drop and placed elsewhere thus gaming the system
                    final Block block = event.getBlock();
                    final ItemStack heldItem = event.getPlayer().getInventory().getItemInMainHand();
                    final SlimefunItem heldSlimefunItem = SlimefunItem.getByItem(heldItem);
                    if (heldSlimefunItem != null
                        && heldSlimefunItem.getId().equals(Stacks.CRUX_GATHERER.getItemId())
                    ) {
                        event.setCancelled(true);
                        block.setType(Material.AIR);
                    }
                    Slimefun.getDatabaseManager().getBlockDataController().removeBlock(block.getLocation());
                    removePurificationRegistry(block);
                }
            },
            new BlockTicker() {
                @Override
                public boolean isSynchronized() {
                    return true;
                }

                @Override
                public void tick(Block block, SlimefunItem item, SlimefunBlockData data) {
                    onTick(block);
                }
            }
        );
    }

    // Todo - Work on performance here
    private void onTick(@Nonnull Block block) {
        final int stepsLeft = getRemainingSteps(block);
        // If no steps left, kill off the block to stop ticking
        if (stepsLeft == 0) {
            block.setType(Material.WATER, true);
            Slimefun.getDatabaseManager().getBlockDataController().removeBlock(block.getLocation());
            Purification.removeValue(block);
            return;
        }

        final UUID owner = getOwner(block);
        boolean canTransform = true;
        for (BlockFace validFace : VALID_FACES) {
            final Block testBlock = block.getRelative(validFace);
            if (!WorldUtils.chunkLoaded(testBlock)) {
                // Neighbouring chunk not loaded: do not load it, and do not die out because of it
                canTransform = false;
                continue;
            }
            if (VALID_MATERIALS.contains(testBlock.getType())
                && canConsume(owner, testBlock)
            ) {
                final double chance = ThreadLocalRandom.current().nextDouble();
                final double required = 0.05 * Netheopoiesis.CRYSTALLINE_SPREAD_MULTIPLIER;

                canTransform = false;
                if (chance <= required) {
                    // testBlock is never a Slimefun block here (see #canConsume), so no data needs removing
                    final UpdateCruxTask task = new UpdateCruxTask(
                        testBlock,
                        Stacks.CRYSTALLINE_CRUX,
                        stepsLeft - 1,
                        owner,
                        () -> canConsume(owner, testBlock),
                        () -> {}
                    );
                    task.runTaskTimer(Netheopoiesis.getInstance(), 1, 20);
                }
            }
        }
        // We can only transform when there is no lava around, to stop turning to cobble
        if (canTransform) {
            block.setType(Material.WATER, true);
            Slimefun.getDatabaseManager().getBlockDataController().removeBlock(block.getLocation());
            Purification.removeValue(block);
        }
    }

    /**
     * Checks whether the given block may be consumed by the spreading crux.
     * Slimefun blocks are never consumed. If the crux has an owner, the owner must be allowed to break the
     * block. Crux without a known owner (thrown in by a dispenser, or created before owners were recorded)
     * may only consume lava.
     */
    private boolean canConsume(@Nullable UUID owner, @Nonnull Block testBlock) {
        if (StorageCacheUtils.hasBlock(testBlock.getLocation())) {
            return false;
        }
        if (owner == null) {
            return testBlock.getType() == Material.LAVA;
        }
        return ProtectionUtils.hasPermission(owner, testBlock, Interaction.BREAK_BLOCK);
    }

    @Nullable
    public UUID getOwner(@Nonnull Block block) {
        final String owner = StorageCacheUtils.getData(block.getLocation(), Keys.BLOCK_OWNER);
        if (owner == null) {
            return null;
        }
        try {
            return UUID.fromString(owner);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public void setRemainingSteps(@Nonnull Block block, int steps) {
        StorageCacheUtils.setData(block.getLocation(), Keys.CRYSTALLINE_STEPS_REMAINING, String.valueOf(steps));
    }

    public int getRemainingSteps(@Nonnull Block block) {
        final String steps = StorageCacheUtils.getData(block.getLocation(), Keys.CRYSTALLINE_STEPS_REMAINING);
        return steps == null ? 0 : Integer.parseInt(steps);
    }
}
