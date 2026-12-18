package boxkit;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.util.Identifier;
import static boxkit.BoxKit.god;
import static boxkit.BoxKit.tr;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;

import java.util.*;

final class PowerPicker {
    private record Option(String id, String name, int max, String blocked, boolean instant,int base) {}
    private final Panel panel;
    private final MinecraftClient client;
    private final boolean enchant;
    private final List<Option> options=new ArrayList<>();
    private int slot, page, level=1, seconds=300, x,y;
    private ItemStack snapshot;
    private Option selected;
    private String message="";

    PowerPicker(Panel panel,MinecraftClient client,boolean enchant){
        this.panel=panel;
        this.client=client;
        this.enchant=enchant;
        slot=client.player.getInventory().selectedSlot;
        if(enchant && stack().isEmpty()){
            for(int i=0;i<9;i++){
                if(!client.player.getInventory().getStack(i).isEmpty()){slot=i;break;}
            }
        }
        reload();
    }
    private ItemStack stack(){return client.player.getInventory().getStack(slot);}

    private void reload(){
        options.clear();
        selected=null;
        page=0;
        level=1;
        message="";
        if(enchant){
            snapshot=stack().copy();
            var existing=EnchantmentHelper.getEnchantments(snapshot);
            var registry=client.world.getRegistryManager().get(RegistryKeys.ENCHANTMENT);
            registry.streamEntries().forEach(entry->{
                var e=entry.value();
                String reason=snapshot.isEmpty()?tr("pickFirst"):god?"":!e.isAcceptableItem(snapshot)?tr("invalid"):
                    existing.getLevel(entry)>0?tr("already",existing.getLevel(entry)):
                    !EnchantmentHelper.isCompatible(existing.getEnchantments(),entry)?tr("clash"):"";
                options.add(new Option(entry.registryKey().getValue().toString(),e.description().getString(),e.getMaxLevel(),reason,false,e.getAnvilCost()));
            });
        }else{
            for(var effect:Registries.STATUS_EFFECT){
                if(effect.isBeneficial()) options.add(new Option(Registries.STATUS_EFFECT.getId(effect).toString(),
                    effect.getName().getString(),256,"",effect.isInstant(),0));
            }
        }
        options.sort(Comparator.comparingInt((Option o)->o.blocked.isEmpty()?0:o.blocked.equals(tr("invalid"))?2:1)
                .thenComparing(Option::id));
    }

    void build(int x,int y){
        this.x=x;
        this.y=y;
        if(enchant){
            for(int i=0;i<9;i++){
                int n=i;
                var b=panel.button(i*25,52,23,"",()->{slot=n;reload();panel.rebuildPicker();});
                b.active=!client.player.getInventory().getStack(i).isEmpty();
            }
        }else{
            int[] durations={30,60,300,600};
            String[] labels={tr("s30"),tr("m1"),tr("m5"),tr("m10")};
            for(int i=0;i<4;i++){
                int duration=durations[i];
                panel.button(i*56,52,54,labels[i],()->{seconds=duration;panel.rebuildPicker();})
                    .active=seconds!=duration && (selected==null || !selected.instant);
            }
        }
        panel.button(226,52,19,"<",()->flip(-1)).active=page>0;
        panel.button(273,52,19,">",()->flip(1)).active=(page+1)*9<options.size();
        for(int i=0;i<9 && page*9+i<options.size();i++){
            Option o=options.get(page*9+i);
            String label=client.textRenderer.trimToWidth(o.name,86);
            var b=panel.button(i%3*98,78+i/3*23,96,label,()->{
                if(o!=selected){selected=o;level=1;}
                message="";
                panel.rebuildPicker();
            });
            b.active=o.blocked.isEmpty();
            b.setTooltip(Tooltip.of(Text.literal(tr("limit",o.name,o.max)+"\n"+o.id+
                (b.active?"":"\n"+o.blocked))));
        }
        if(selected==null) return;
        var slider=new SliderWidget(x+24,y+149,244,20,Text.empty(),fraction()){
            @Override protected void applyValue(){level=Levels.fromSlider(value,selected.max);}
            @Override protected void updateMessage(){setMessage(levelText());}
            @Override public void renderWidget(DrawContext g,int mx,int my,float delta){
                int l=getX(),t=getY(),w=getWidth();
                int tip=l+4+(int)Math.round((w-8)*fraction());
                Neon.plate(g,l,t,w,0xFF091728,0xFF29506C);
                g.fill(l+3,t+2,tip,t+18,Neon.tint());
                g.fill(l+3,t+17,tip,t+19,Neon.accent());
                g.fill(tip-2,t+14,tip+2,t+20,Neon.accent());
                g.drawCenteredTextWithShadow(client.textRenderer,getMessage(),l+w/2,t+4,0xFFFFFF);
            }
        };
        slider.setMessage(levelText());
        slider.active=selected.max>1;
        panel.slider(slider);
        panel.button(0,149,22,"−",()->adjust(-1));
        panel.button(270,149,22,"+",()->adjust(1));
        panel.button(0,174,292,enchant?tr(god?"freeSlot":"normalSlot",slot+1):
            tr("giveSelf",selected.instant?tr("instant"):tr("duration",seconds)),this::apply);
    }
    private double fraction(){return selected.max==1?1:(level-1.0)/(selected.max-1);}
    private Text levelText(){return Text.literal(tr("levelLabel",selected.name,level,selected.max));}
    private void adjust(int delta){
        level=Math.clamp(level+delta,1,selected.max);
        panel.rebuildPicker();
    }
    private void flip(int delta){
        page+=delta;
        selected=null;
        message="";
        panel.rebuildPicker();
    }
    private void apply(){
        if(enchant){
            if(stack().isEmpty() || !ItemStack.areEqual(stack(),snapshot)){
                reload();
                message=tr("retry");
                panel.rebuildPicker();
                return;
            }
            if(client.player.experienceLevel<Levels.cost(god,selected.base,level)) return;
            var id=Identifier.of(selected.id);
            if(ClientPlayNetworking.canSend(Workshop.Request.ID)){
                ClientPlayNetworking.send(new Workshop.Request(god,slot,id,level,snapshot));
            }else{
                message=tr("needServer");
                return;
            }
            panel.close();
        }else{
            panel.command(Levels.effect(selected.id,selected.instant?1:seconds,level));
        }
    }
    void draw(DrawContext g,int mx,int my){
        var font=client.textRenderer;
        g.drawCenteredTextWithShadow(font,(page+1)+"/"+Math.max(1,(options.size()+8)/9),x+259,y+58,0xFFFFFF);
        if(selected!=null){
            int index=options.indexOf(selected)%9;
            int left=x+index%3*98,top=y+98+index/3*23;
            g.fill(left,top,left+96,top+2,Neon.accent());
        }else{
            String hint=enchant?tr("chooseItem"):tr("chooseEffect");
            g.drawCenteredTextWithShadow(font,hint,x+146,y+157,Neon.accent());
            String detail=enchant?(god?tr("godHint"):tr("gray")):tr("timeHint");
            g.drawCenteredTextWithShadow(font,detail,x+146,y+176,0xB0CADA);
        }
        int cost=enchant && selected!=null?Levels.cost(god,selected.base,level):0;
        int xp=client.player.experienceLevel;
        String foot=enchant?(god?tr("free"):
            tr("xp",xp)+(selected==null?tr("pricing"):tr("cost",cost)+(xp<cost?tr("low"):""))):
            tr("buffHint");
        if(!message.isEmpty()) foot=message;
        g.drawTextWithShadow(font,font.trimToWidth(foot,258),x+1,y+200,cost>xp?0xFFFF817D:Neon.accent());
        if(enchant){
            int left=x+25*slot;
            g.fill(left,y+72,left+23,y+74,Neon.accent());
            for(int i=0;i<9;i++){
                var item=client.player.getInventory().getStack(i);
                int px=x+i*25;
                g.drawItem(item,px+3,y+54);
                if(!item.isEmpty() && mx>=px && mx<px+23 && my>=y+52 && my<y+72)
                    g.drawItemTooltip(font,item,mx,my);
            }
        }
    }
}
