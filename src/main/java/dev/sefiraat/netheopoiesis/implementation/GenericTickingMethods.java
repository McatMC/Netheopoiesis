package dev.sefiraat.netheopoiesis.implementation;

import com.xzavier0722.mc.plugin.slimefun4.storage.controller.SlimefunBlockData;
import com.xzavier0722.mc.plugin.slimefun4.storage.util.StorageCacheUtils;
import dev.sefiraat.netheopoiesis.api.items.GenericTickingSeed;
import dev.sefiraat.netheopoiesis.api.items.NetherCrux;
import dev.sefiraat.netheopoiesis.api.items.NetherSeed;
import dev.sefiraat.netheopoiesis.utils.ProtectionUtils;
import dev.sefiraat.netheopoiesis.utils.Theme;
import dev.sefiraat.netheopoiesis.utils.WorldUtils;
import io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.Interaction;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import javax.annotation.Nonnull;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Holds the methods for the {@link GenericTickingSeed}'s consumer
 */
public final class GenericTickingMethods {

    private static final Set<String> WALSHY_MESSAGES = Set.of(
        ":NotLikeThis:",
        ":LuL:",
        ":PepeHands:",
        "This is why we can't have nice things...",
        "arrrrgggghhhhhhhhh",
        "reeeeeeeeee",
        "**screams into muted mic**",
        "Oh god, what even is this...",
        "Have you heard about our lord and saviour, Cloudflare?",
        "SlimeFun....",
        "zzz... Workers....  workers..... workers... zzz...",
        "zzz... Pages....  Pages..... Pages... zzz..."
    );

    private static final Set<String> ALESSIO_MESSAGES = Set.of(
        "beepboop",
        "*whips out MSPaint*",
        "(\uD835\uDC4E + \uD835\uDC4F)" +
            "\uD835\uDC5B = ∑(" +
            "\uD835\uDC5B" +
            "\uD835\uDC58" +
            ") \uD835\uDC4E" +
            "\uD835\uDC58\uD835\uDC4F" +
            "\uD835\uDC5B",
        "World Gen!!!!1!!!",
        "1 + 1 = 3... Me Smort",
        "Hawaiian Pizza is the best, yummy yummy in my tummy.",
        "Teaching Sefi how to make a sphere.... *internally screaming*"
    );

    private GenericTickingMethods() {
        throw new IllegalStateException("Utility class");
    }

    public static void onTickSpindleSeed(@Nonnull TickParameters params) {
        double randomChance = ThreadLocalRandom.current().nextDouble();
        if (randomChance <= 0.05) {
            final Location randomLocation = WorldUtils.randomLocation(params.getLocation(), 3, 2, 2);
            if (!WorldUtils.chunkLoaded(randomLocation)) {
                return;
            }
            final Block block = randomLocation.getBlock();

            // the first block we spawn on needs to be AIR
            if (block.getType() != Material.AIR) {
                return;
            }

            final Block blockBelow = block.getRelative(BlockFace.DOWN);
            final SlimefunItem possibleCrux = StorageCacheUtils.getSfItem(blockBelow.getLocation());

            // And the block below must be a valid crux
            if (possibleCrux instanceof NetherCrux crux
                && params.getSeed().getPlacements().contains(crux.getId())
                && canPlace(params, block)
            ) {
                block.setType(Material.OAK_LOG);
            }
        }
    }

    public static void onTickSweetSeed(@Nonnull TickParameters params) {
        double randomChance = ThreadLocalRandom.current().nextDouble();
        if (randomChance <= 0.1) {
            final Location randomLocation = WorldUtils.randomLocation(params.getLocation(), 3, 2, 2);
            if (!WorldUtils.chunkLoaded(randomLocation)) {
                return;
            }
            final Block block = randomLocation.getBlock();

            // the first block we spawn on needs to be AIR and Biome DESERT
            if (block.getType() != Material.AIR) {
                return;
            }

            final Block blockBelow = block.getRelative(BlockFace.DOWN);
            final SlimefunItem possibleCrux = StorageCacheUtils.getSfItem(blockBelow.getLocation());

            // And the block below must be a valid crux
            if (blockBelow.getType() == Material.SAND
                && possibleCrux instanceof NetherCrux crux
                && params.getSeed().getPlacements().contains(crux.getId())
                && canPlace(params, block)
            ) {
                block.setType(Material.SUGAR_CANE);
            }
        }
    }

    public static void onTickSpineySeed(@Nonnull TickParameters params) {
        double randomChance = ThreadLocalRandom.current().nextDouble();
        if (randomChance <= 0.1) {
            final Location randomLocation = WorldUtils.randomLocation(params.getLocation(), 3, 2, 2);
            if (!WorldUtils.chunkLoaded(randomLocation)) {
                return;
            }
            final Block block = randomLocation.getBlock();

            // the first block we spawn on needs to be AIR
            // (the original condition was inverted and replaced any non-air block outside of deserts)
            if (block.getType() != Material.AIR) {
                return;
            }

            final Block blockBelow = block.getRelative(BlockFace.DOWN);
            final SlimefunItem possibleCrux = StorageCacheUtils.getSfItem(blockBelow.getLocation());

            // And the block below must be a valid crux
            if (possibleCrux instanceof NetherCrux crux
                && params.getSeed().getPlacements().contains(crux.getId())
                && canPlace(params, block)
            ) {
                block.setType(Material.CACTUS);
            }
        }
    }

    public static void onTickOakendranSeed(@Nonnull TickParameters params) {
        double randomChance = ThreadLocalRandom.current().nextDouble();
        if (randomChance <= 0.5) {
            final Location randomLocation = WorldUtils.randomLocation(params.getLocation(), 3, 2, 2);
            if (!WorldUtils.chunkLoaded(randomLocation)) {
                return;
            }
            final Block block = randomLocation.getBlock();

            // the first block we spawn on needs to be AIR
            if (block.getType() != Material.AIR) {
                return;
            }

            final Block blockBelow = block.getRelative(BlockFace.DOWN);
            final SlimefunItem possibleCrux = StorageCacheUtils.getSfItem(blockBelow.getLocation());

            // And the block below must be a valid crux
            if (possibleCrux instanceof NetherCrux crux
                && params.getSeed().getPlacements().contains(crux.getId())
                && canPlace(params, block)
                && treeAreaLoaded(block)
            ) {
                // Only place tree blocks where the owner may build and never over Slimefun blocks
                // (World#generateTree does not fire StructureGrowEvent, so protection plugins cannot catch it)
                final UUID owner = params.getSeed().getOwner(params.getLocation());
                block.getWorld().generateTree(
                    block.getLocation(),
                    ThreadLocalRandom.current(),
                    TreeType.TREE,
                    state -> !StorageCacheUtils.hasBlock(state.getLocation())
                        && ProtectionUtils.hasPermission(owner, state.getLocation(), Interaction.PLACE_BLOCK)
                );
            }
        }
    }

    public static void onTickHateFilledSeed(@Nonnull TickParameters params) {
        double randomChance = ThreadLocalRandom.current().nextDouble();
        if (randomChance <= 0.05) {
            final Location location = WorldUtils.randomLocation(params.getLocation(), 3, 2, 2);
            if (!WorldUtils.chunkLoaded(location)) {
                return;
            }
            final UUID owner = params.getSeed().getOwner(params.getLocation());
            if (!ProtectionUtils.hasPermission(owner, location, Interaction.BREAK_BLOCK)) {
                return;
            }
            location.getWorld().createExplosion(location, 2F, true, false);
        }
    }

    /**
     * The seed's owner must be allowed to place a block at the target, and the target must not be a Slimefun block
     */
    private static boolean canPlace(@Nonnull TickParameters params, @Nonnull Block block) {
        return !StorageCacheUtils.hasBlock(block.getLocation())
            && ProtectionUtils.hasPermission(
                params.getSeed().getOwner(params.getLocation()),
                block,
                Interaction.PLACE_BLOCK
            );
    }

    /**
     * A small oak can spread its leaves 2 blocks out, make sure we do not load neighbouring chunks
     */
    private static boolean treeAreaLoaded(@Nonnull Block block) {
        final World world = block.getWorld();
        for (int x = -2; x <= 2; x += 4) {
            for (int z = -2; z <= 2; z += 4) {
                if (!world.isChunkLoaded((block.getX() + x) >> 4, (block.getZ() + z) >> 4)) {
                    return false;
                }
            }
        }
        return true;
    }

    public static void onTickPulsingSeed(@Nonnull TickParameters parameters) {
        // Todo set up beacon effects
    }

    public static void onWalshyIsMad(@Nonnull TickParameters params) {
        tryBroadcastRandomMessage(params.getLocation(), Theme.ERROR, WALSHY_MESSAGES);
    }

    public static void onAlessioTeach(@Nonnull TickParameters params) {
        tryBroadcastRandomMessage(params.getLocation(), Theme.SUCCESS, ALESSIO_MESSAGES);
    }

    @ParametersAreNonnullByDefault
    private static void tryBroadcastRandomMessage(Location location, Theme theme, Set<String> set) {
        final double chance = ThreadLocalRandom.current().nextDouble();

        if (chance > 0.1) {
            return;
        }

        final World world = location.getWorld();
        final Collection<Entity> entities = world.getNearbyEntities(location, 10, 10, 10);
        final String message = set.stream()
                                  .skip(ThreadLocalRandom.current().nextInt(set.size()))
                                  .findFirst()
                                  .orElse("");

        for (Entity entity : entities) {
            if (entity instanceof Player player) {
                player.sendMessage(theme + message);
            }
        }
    }

    public static class TickParameters {
        private final Location location;
        private final NetherSeed seed;
        private final SlimefunBlockData data;

        @ParametersAreNonnullByDefault
        public TickParameters(Location location, NetherSeed seed, SlimefunBlockData data) {
            this.location = location;
            this.seed = seed;
            this.data = data;
        }

        public Location getLocation() {
            return location.clone();
        }

        public NetherSeed getSeed() {
            return seed;
        }

        public SlimefunBlockData getData() {
            return data;
        }
    }
}
