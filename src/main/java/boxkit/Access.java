package boxkit;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import java.util.WeakHashMap;

record Access(boolean allowed) implements CustomPayload {
    static final Id<Access> ID=new Id<>(Identifier.of("boxkit","access"));
    static final PacketCodec<RegistryByteBuf,Access> CODEC=PacketCodec.of(
        (value,buf)->buf.writeBoolean(value.allowed),buf->new Access(buf.readBoolean()));
    @Override public Id<Access> getId(){return ID;}

    private static GodPolicy policy=GodPolicy.OFF;
    static boolean permits(ServerPlayerEntity p){
        boolean host=!p.getServer().isDedicated() && p.getServer().isHost(p.getGameProfile());
        return !p.isSpectator() && policy.permits(host,p.isCreative(),p.hasPermissionLevel(policy.opLevel()));
    }

    static void init(){
        var sent=new WeakHashMap<ServerPlayerEntity,Boolean>();
        PayloadTypeRegistry.playS2C().register(ID,CODEC);
        ServerLifecycleEvents.SERVER_STARTING.register(s->{
            sent.clear();
            policy=GodPolicy.read(FabricLoader.getInstance().getConfigDir().resolve("boxkit-server.properties"));
        });
        ServerTickEvents.END_SERVER_TICK.register(s->{
            if(s.getTicks()%10!=0) return;
            for(var p:s.getPlayerManager().getPlayerList()){
                if(!ServerPlayNetworking.canSend(p,ID)) continue;
                boolean allowed=permits(p);
                if(Boolean.valueOf(allowed).equals(sent.put(p,allowed))) continue;
                ServerPlayNetworking.send(p,new Access(allowed));
            }
        });
    }
}
