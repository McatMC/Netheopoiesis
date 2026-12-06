package dev.sefiraat.netheopoiesis.integrations;

import java.util.concurrent.CompletableFuture;
import java.util.function.BooleanSupplier;
import org.bukkit.entity.Player;
import top.miaomc.skycore.MiaoSkyCore;
import top.miaomc.skycore.resworld.ResKind;
import top.miaomc.skycore.resworld.ResWorldService;

/** Only loaded after the optional core plugin is confirmed to be enabled. */
public final class MiaoSkyCoreBridge {
    private MiaoSkyCoreBridge() {}

    public static CompletableFuture<Boolean> goEnd(Player player, BooleanSupplier ready) {
        ResWorldService worlds = MiaoSkyCore.get().services().get(ResWorldService.class);
        if (worlds == null) {
            player.sendMessage("§c资源世界服务未开启，末影蛋糕未消耗。");
            return CompletableFuture.completedFuture(false);
        }
        return worlds.goAsync(player, ResKind.END, ready);
    }
}
