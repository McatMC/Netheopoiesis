package top.miaomc.lab;

import com.xzavier0722.mc.plugin.slimefun4.storage.controller.EcosystemStorage;
import dev.sefiraat.netheopoiesis.Netheopoiesis;
import dev.sefiraat.netheopoiesis.Purification;
import dev.sefiraat.netheopoiesis.Registry;
import io.github.thebusybiscuit.slimefun4.api.events.PlayerRightClickEvent;
import io.github.thebusybiscuit.slimefun4.api.items.*;
import io.github.thebusybiscuit.slimefun4.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun4.libraries.dough.protection.*;
import java.nio.file.Path;
import java.util.jar.JarFile;
import java.util.function.BiPredicate;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.entity.Item;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginDescriptionFile;
import org.bukkit.plugin.java.JavaPluginLoader;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.*;
import org.mockbukkit.mockbukkit.world.WorldMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

abstract class EcosystemEnvironment {
    @TempDir Path directory;
    ServerMock server;
    WorldMock world;
    PlayerMock player;
    TestNetheo plugin;
    EcosystemStorage storage;
    BiPredicate<Location,Interaction> permission=(at,action)->true;
    @BeforeEach void start() throws Exception {
        server=MockBukkit.mock();
        Slimefun sf;
        try(var jar=new JarFile(Path.of(Slimefun.class.getProtectionDomain().getCodeSource().getLocation().toURI()).toFile())) {
            sf=new Slimefun(new JavaPluginLoader(server),new PluginDescriptionFile(jar.getInputStream(jar.getJarEntry("plugin.yml"))),
                directory.resolve("Slimefun").toFile(),directory.resolve("Slimefun.jar").toFile());
        }
        server.getPluginManager().registerLoadedPlugin(sf);server.getPluginManager().enablePlugin(sf);
        Slimefun.getCfg().setValue("URID.enable-tickers",true);
        storage=new EcosystemStorage(sf);
        plugin=MockBukkit.loadWith(TestNetheo.class,new PluginDescriptionFile(new java.io.StringReader(
            "name: NetheoChecks\nversion: 1.0\nmain: top.miaomc.lab.EcosystemEnvironment$TestNetheo\napi-version: '1.21'\ndepend: [Slimefun]\n")));
        // Only the NMS skull texture adapter is unavailable in MockBukkit. Keep real breeding,
        // block data, owner and recipe logic; visual skin application is outside this suite.
        var unsafeField=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");unsafeField.setAccessible(true);
        var unsafe=(sun.misc.Unsafe)unsafeField.get(null);
        var head=io.github.thebusybiscuit.slimefun4.libraries.dough.skins.PlayerHead.class;
        Class.forName(head.getName());var adapter=head.getDeclaredField("adapter");
        io.github.thebusybiscuit.slimefun4.libraries.dough.skins.nms.PlayerHeadAdapter displayOnly=(block,profile,update)->{};
        unsafe.putObject(unsafe.staticFieldBase(adapter),unsafe.staticFieldOffset(adapter),displayOnly);
        var start=Slimefun.getIntegrations().getClass().getDeclaredMethod("onServerStart");start.setAccessible(true);start.invoke(Slimefun.getIntegrations());
        Slimefun.getProtectionManager().registerModule(server.getPluginManager(),plugin.getName(),ignored->new ProtectionModule() {
            public void load() {}
            public String getName() { return "ecosystem-test"; }
            public Plugin getPlugin() { return plugin; }
            public boolean hasPermission(OfflinePlayer who,Location at,Interaction action) { return permission.test(at,action); }
        });
        world=server.addSimpleWorld("ecosystem_checks");world.setEnvironment(World.Environment.NETHER);
        player=server.addPlayer();player.teleport(new Location(world,8,65,8));
    }
    @AfterEach void stop() { MockBukkit.unmock(); }
    ItemGroup group() { return new ItemGroup(new NamespacedKey(plugin,"checks"),new ItemStack(Material.PAPER)); }
    SlimefunItemStack stack(String id,Material type) { return new SlimefunItemStack(id,type,id); }
    Block block(int x,int y,int z,Material type) { var block=world.getBlockAt(x,y,z);block.setType(type);block.getChunk().load();return block; }
    PlayerRightClickEvent click(Block block,ItemStack held) {
        player.getInventory().setItemInMainHand(held);
        return new PlayerRightClickEvent(new PlayerInteractEvent(player,Action.RIGHT_CLICK_BLOCK,
            player.getInventory().getItemInMainHand(),block,BlockFace.UP,EquipmentSlot.HAND));
    }
    long drops() { return world.getEntities().stream().filter(Item.class::isInstance).filter(org.bukkit.entity.Entity::isValid).count(); }
    static Object call(Object target,Class<?> owner,String method,Class<?>[] args,Object... values) throws Exception {
        var m=owner.getDeclaredMethod(method,args);m.setAccessible(true);return m.invoke(target,values);
    }
    static void field(Class<?> type,String name,Object target,Object value) {
        try { var f=type.getDeclaredField(name);f.setAccessible(true);f.set(target,value); }
        catch(ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    public static class TestNetheo extends Netheopoiesis {
        @Override public void onEnable() {
            field(Netheopoiesis.class,"instance",null,this);
            field(Purification.class,"instance",null,null);field(Registry.class,"instance",null,null);
            new Purification();new Registry();
        }
        @Override public void onDisable() {
            field(Netheopoiesis.class,"instance",null,null);
            field(Purification.class,"instance",null,null);field(Registry.class,"instance",null,null);
        }
    }
}
