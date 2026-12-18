package boxkit;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import java.nio.file.*;
import java.io.IOException;
import java.util.Properties;

public final class BoxKit implements ClientModInitializer {
    static final Properties data = new Properties();
    static final Path file = FabricLoader.getInstance().getConfigDir().resolve("boxkit.properties");
    static final String[] slots = {"home","mine","village","base","death"};
    static boolean hud,god,allowed;
    static String tr(String key,Object... args){return Text.translatable("boxkit."+key,args).getString();}
    static String slotName(int slot){return tr(slots[slot]);}
    static int target = -1;
    static String world;
    private boolean dead;

    static String dimension(MinecraftClient c) { return c.world.getRegistryKey().getValue().toString(); }
    static String coords(BlockPos p) { return p.getX()+" "+p.getY()+" "+p.getZ(); }
    static String key(int slot) { return world+"#"+slot; }

    static void save(MinecraftClient c) {
        data.setProperty("hud", Boolean.toString(hud));
        Path tmp = file.resolveSibling("boxkit.properties.tmp");
        try {
            try (var out = Files.newOutputStream(tmp)) { data.store(out,"BoxKit"); }
            Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            c.player.sendMessage(Text.literal(tr("saveError")),false);
        }
    }

    static void mark(MinecraftClient c,int slot) {
        data.setProperty(key(slot),dimension(c)+" "+coords(c.player.getBlockPos()));
        save(c);
    }

    static String guide(MinecraftClient c) {
        if (target < 0) return "";
        String[] v = data.getProperty(key(target),"").split(" ");
        if (v.length != 4) return "";
        if (!dimension(c).equals(v[0])) return slotName(target)+tr("other");
        try {
            var p = c.player.getBlockPos();
            int x=Integer.parseInt(v[1])-p.getX(), y=Integer.parseInt(v[2])-p.getY(), z=Integer.parseInt(v[3])-p.getZ();
            return slotName(target)+"  "+(x<0?tr("west"):tr("east"))+Math.abs(x)+"  "+(z<0?tr("north"):tr("south"))+Math.abs(z)+"  "+(y<0?tr("down"):tr("up"))+Math.abs(y);
        } catch (NumberFormatException e) { return ""; }
    }

    @Override public void onInitializeClient() {
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(Access.ID,(access,ctx)->{
            allowed=access.allowed();
            if(!allowed && god){
                god=false;
                if(ctx.client().currentScreen instanceof Panel panel) panel.close();
            }
        });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler,c)->{
            allowed=false;
            god=false;
            world=null;
            target=-1;
        });
        if (Files.exists(file)) {
            try (var in=Files.newInputStream(file)) { data.load(in); }
            catch (IOException | IllegalArgumentException e) { System.err.println("BoxKit: "+e); }
        }
        hud = Boolean.parseBoolean(data.getProperty("hud","true"));
        var open=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.boxkit.open",66,"category.boxkit"));
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            if (c.player==null || c.world==null) { world=null; target=-1; dead=false; god=false; return; }
            if (world==null) {
                var server=c.getCurrentServerEntry();
                world=c.getServer()!=null ? "local:"+c.getServer().getSavePath(WorldSavePath.ROOT).normalize()
                    : "remote:"+(server!=null?server.address:c.getNetworkHandler().getConnection().getAddress());
            }
            if (c.player.isDead() && !dead) mark(c,4);
            dead=c.player.isDead();
            while(open.wasPressed()) if (!dead && c.currentScreen==null) c.setScreen(new Panel());
        });
        HudRenderCallback.EVENT.register((g,t) -> {
            var c=MinecraftClient.getInstance();
            if (!hud || c.options.hudHidden || c.player==null || c.world==null || c.currentScreen!=null || c.getDebugHud().shouldShowDebugHud()) return;
            long ticks=Math.floorMod(c.world.getTimeOfDay()+6000,24000);
            String line="XYZ  "+coords(c.player.getBlockPos())+"   |   %02d:%02d".formatted(ticks/1000,ticks%1000*60/1000);
            String nav=guide(c);
            int w=Math.max(c.textRenderer.getWidth(line),c.textRenderer.getWidth(nav));
            g.fill(5,5,w+19,nav.isEmpty()?23:36,0xBE101D2A);
            g.fill(5,5,7,nav.isEmpty()?23:36,0xFF58E0BD);
            g.drawTextWithShadow(c.textRenderer,line,12,10,0xFFFFFF);
            if (!nav.isEmpty()) g.drawTextWithShadow(c.textRenderer,nav,12,23,0x71EFCC);
        });
    }
}
