package com.xzavier0722.mc.plugin.slimefun4.storage.controller;

import io.github.thebusybiscuit.slimefun4.core.config.SlimefunDatabaseManager;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import java.util.HashMap;
import java.util.Map;
import org.bukkit.Location;

/** In-memory storage boundary. This suite does not assert database durability. */
public final class EcosystemStorage extends SlimefunDatabaseManager {
    private final Map<Location, SlimefunBlockData> records = new HashMap<>();
    private final BlockDataController blocks = new BlockDataController() {
        @Override public SlimefunBlockData getBlockData(Location at) { return records.get(at); }
        @Override public SlimefunBlockData getBlockDataFromCache(Location at) { return records.get(at); }
        @Override public SlimefunBlockData createBlock(Location at, String id) { return record(at,id); }
        @Override public void removeBlock(Location at) { records.remove(at); }
        @Override public java.util.Optional<SlimefunUniversalBlockData> getUniversalBlockDataFromCache(Location at) {
            return java.util.Optional.empty();
        }
    };
    public EcosystemStorage(Slimefun plugin) throws Exception {
        super(plugin);
        var field=Slimefun.class.getDeclaredField("databaseManager");field.setAccessible(true);field.set(plugin,this);
    }
    public SlimefunBlockData record(Location at,String id) {
        var data=new SlimefunBlockData(at,id) {
            { setIsDataLoaded(true); }
            @Override public void scheduleUpdateData(String key) {}
        };
        records.put(at,data);return data;
    }
    @Override public BlockDataController getBlockDataController() { return blocks; }
    @Override public void shutdown() {}
}
