package dev.sefiraat.netheopoiesis.implementation.tasks;

import com.xzavier0722.mc.plugin.slimefun4.storage.util.StorageCacheUtils;
import com.xzavier0722.mc.plugin.slimefun4.storage.controller.SlimefunBlockData;
import dev.sefiraat.netheopoiesis.Purification;
import dev.sefiraat.netheopoiesis.utils.Keys;
import dev.sefiraat.netheopoiesis.utils.WorldUtils;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.scheduler.BukkitRunnable;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Converts the same block that was selected for spreading, after rechecking its state and permission.
 * The fork removes cached data synchronously and queues deletion/insertion in location order, so keep
 * the original record until this task commits rather than leaving an unowned block for one tick.
 */
public class UpdateCruxTask extends BukkitRunnable {

    @Nonnull
    private final Block block;
    @Nonnull
    private final SlimefunItemStack crux;
    private final int steps;
    @Nullable
    private final UUID owner;
    private final BlockData expected;
    private final SlimefunBlockData expectedRecord;
    private final BooleanSupplier permitted;
    private final Runnable afterSpread;

    public UpdateCruxTask(@Nonnull Block block, @Nonnull SlimefunItemStack crux) {
        this(block, crux, -1);
    }

    public UpdateCruxTask(@Nonnull Block block, @Nonnull SlimefunItemStack crux, int spreadStepsRemaining) {
        this(block, crux, spreadStepsRemaining, null);
    }

    public UpdateCruxTask(@Nonnull Block block,
                          @Nonnull SlimefunItemStack crux,
                          int spreadStepsRemaining,
                          @Nullable UUID owner
    ) {
        this(block, crux, spreadStepsRemaining, owner, () -> true, () -> {});
    }

    public UpdateCruxTask(@Nonnull Block block, @Nonnull SlimefunItemStack crux, int steps,
                         @Nullable UUID owner, @Nonnull BooleanSupplier permitted, @Nonnull Runnable afterSpread) {
        this.block = block;
        this.crux = crux;
        this.steps = steps;
        this.owner = owner;
        this.expected = block.getBlockData().clone();
        this.expectedRecord = StorageCacheUtils.getBlock(block.getLocation());
        this.permitted = permitted;
        this.afterSpread = afterSpread;
    }

    @Override
    public void run() {
        cancel();
        if (!WorldUtils.chunkLoaded(block) || !expected.equals(block.getBlockData())
            || StorageCacheUtils.getBlock(block.getLocation()) != expectedRecord
            || !permitted.getAsBoolean()) {
            return;
        }
        if (expectedRecord != null) {
            Slimefun.getDatabaseManager().getBlockDataController().removeBlock(block.getLocation());
        }
        Purification.removeValue(block);
        block.setType(crux.getType());
        Slimefun.getDatabaseManager().getBlockDataController().createBlock(block.getLocation(), crux.getItemId());
        
        if (steps > -1) {
            StorageCacheUtils.setData(block.getLocation(), Keys.CRYSTALLINE_STEPS_REMAINING, String.valueOf(this.steps));
        }
        if (owner != null) {
            StorageCacheUtils.setData(block.getLocation(), Keys.BLOCK_OWNER, owner.toString());
        }
        afterSpread.run();
    }
}
