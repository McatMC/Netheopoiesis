package dev.sefiraat.netheopoiesis.listeners;

import com.xzavier0722.mc.plugin.slimefun4.storage.util.StorageCacheUtils;
import dev.sefiraat.netheopoiesis.implementation.Stacks;
import dev.sefiraat.netheopoiesis.implementation.flora.CrystallineCrux;
import dev.sefiraat.netheopoiesis.utils.Keys;
import dev.sefiraat.netheopoiesis.utils.ProtectionUtils;
import dev.sefiraat.netheopoiesis.utils.WorldUtils;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItemStack;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;

import javax.annotation.Nonnull;
import java.util.UUID;

/**
 * This listener is to catch Crystalline seeds as they touch lava, at which point the
 * lava is converted to a CrystallineCrux
 */
public class CrystallineSeedListener implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSeedEntersLava(@Nonnull EntityDamageEvent event) {
        final Entity entity = event.getEntity();

        if (!(entity instanceof Item item)
            || event.getCause() != EntityDamageEvent.DamageCause.LAVA
            || !WorldUtils.inNether(entity)
        ) {
            return;
        }

        final SlimefunItem slimefunItem = SlimefunItem.getByItem(item.getItemStack());

        if (slimefunItem == null || !slimefunItem.getId().equals(Stacks.CRYSTALLINE_SEED.getItemId())) {
            return;
        }

        final Block block = event.getEntity().getLocation().getBlock();

        if (block.getType() == Material.LAVA && !StorageCacheUtils.hasBlock(block.getLocation())) {
            final UUID thrower = item.getThrower();
            if (thrower != null && !ProtectionUtils.hasPermission(thrower, block, Interaction.PLACE_BLOCK)) {
                // Not allowed here: let the seed burn as usual
                return;
            }
            event.setCancelled(true);
            final SlimefunItemStack crux = Stacks.CRYSTALLINE_CRUX;
            block.setType(crux.getType());
            BlockStorage.store(block, crux.getItemId());
            StorageCacheUtils.setData(block.getLocation(), Keys.CRYSTALLINE_STEPS_REMAINING, String.valueOf(CrystallineCrux.STEPS));
            if (thrower != null) {
                // Record the thrower as owner so the spreading crux can be protection checked
                StorageCacheUtils.setData(block.getLocation(), Keys.BLOCK_OWNER, thrower.toString());
            }
            final ItemStack remaining = item.getItemStack().clone();
            if (remaining.getAmount() == 1) {
                item.remove();
            } else {
                remaining.setAmount(remaining.getAmount() - 1);
                item.setItemStack(remaining);
                item.setFireTicks(0);
            }
        }
    }
}
