package boxkit;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class Workshop implements ModInitializer {
    record Request(boolean god,int slot,Identifier id,int level,ItemStack expected) implements CustomPayload {
        static final Id<Request> ID=new Id<>(Identifier.of("boxkit","workshop"));
        static final PacketCodec<RegistryByteBuf,Request> CODEC=PacketCodec.of(Request::write,Request::new);
        Request(RegistryByteBuf b){
            this(b.readBoolean(),b.readByte(),b.readIdentifier(),b.readVarInt(),ItemStack.OPTIONAL_PACKET_CODEC.decode(b));
        }
        void write(RegistryByteBuf b){
            b.writeBoolean(god);
            b.writeByte(slot);
            b.writeIdentifier(id);
            b.writeVarInt(level);
            ItemStack.OPTIONAL_PACKET_CODEC.encode(b,expected);
        }
        @Override public Id<Request> getId(){return ID;}
    }

    @Override public void onInitialize(){
        Access.init();
        PayloadTypeRegistry.playC2S().register(Request.ID,Request.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Request.ID,(r,ctx)->{
            var p=ctx.player();
            Text result=apply(p,r);
            if(result!=null) p.sendMessage(Text.literal("BoxKit · ").append(result),false);
        });
    }

    static ItemStack enchanted(ItemStack original,RegistryEntry<Enchantment> entry,int level){
        var result=original.copy();
        var type=original.isOf(Items.ENCHANTED_BOOK)?DataComponentTypes.STORED_ENCHANTMENTS:DataComponentTypes.ENCHANTMENTS;
        var builder=new ItemEnchantmentsComponent.Builder(result.getOrDefault(type,ItemEnchantmentsComponent.DEFAULT));
        builder.set(entry,level);
        result.set(type,builder.build());
        return result;
    }

    private static Text apply(ServerPlayerEntity p,Request r){
        if(!p.isAlive() || p.isSpectator() || p.currentScreenHandler!=p.playerScreenHandler) return Text.translatable("boxkit.inventory");
        boolean host=!p.getServer().isDedicated() && p.getServer().isHost(p.getGameProfile());
        if(r.god ? !Access.permits(p) : !host && !p.hasPermissionLevel(2)) return Text.translatable("boxkit.denied");
        var inventory=p.getInventory();
        if(r.slot==-1 && r.god){
            var item=Registries.ITEM.get(r.id);
            if(item==null || item==Items.AIR || r.level<1 || r.level>item.getMaxCount()) return Text.translatable("boxkit.item");
            var stack=item.getDefaultStack().copyWithCount(r.level);
            inventory.offerOrDrop(stack);
            p.playerScreenHandler.sendContentUpdates();
            return null;
        }
        if(r.slot<0 || r.slot>=9) return Text.translatable("boxkit.slot");
        var stack=inventory.getStack(r.slot);
        if(stack.isEmpty() || !ItemStack.areEqual(stack,r.expected)) return Text.translatable("boxkit.changed");
        var entry=p.getRegistryManager().get(RegistryKeys.ENCHANTMENT).getEntry(r.id).orElse(null);
        if(entry==null || r.level<1 || r.level>entry.value().getMaxLevel()) return Text.translatable("boxkit.level");
        var current=EnchantmentHelper.getEnchantments(stack);
        if(!r.god && (!entry.value().isAcceptableItem(stack) ||
            !EnchantmentHelper.isCompatible(current.getEnchantments(),entry))) return Text.translatable("boxkit.conflict");
        int cost=Levels.cost(r.god,entry.value().getAnvilCost(),r.level);
        if(p.experienceLevel<cost) return Text.translatable("boxkit.insufficient",cost);
        var updated=enchanted(stack,entry,r.level);
        if(ItemStack.areEqual(updated,stack)) return Text.translatable("boxkit.same");
        inventory.setStack(r.slot,updated);
        if(cost>0) p.addExperienceLevels(-cost);
        inventory.markDirty();
        p.playerScreenHandler.sendContentUpdates();
        return Text.translatable("boxkit.done",cost);
    }
}
