package boxkit;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import java.util.*;
import static boxkit.BoxKit.*;

final class Panel extends Screen {
    private final String[] tabs={tr("tools"),tr("markers"),tr("items"),tr("world"),tr("enchant"),tr("effects")};
    private PowerPicker picker;
    private final List<Item> items=new ArrayList<>();
    private final List<ButtonWidget> cells=new ArrayList<>();
    private int x,y,tab,page;
    private String query="",note="";
    private TextFieldWidget search;
    private ButtonWidget prev,next;

    Panel(){super(Text.literal(tr("title")));}
    ButtonWidget button(int dx,int dy,int w,String label,Runnable action){
        return addDrawableChild(new Neon(x+dx,y+dy,w,label,action));
    }
    private boolean lastAllowed;
    @Override public void tick(){if(lastAllowed!=allowed) clearAndInit();}
    private void mode(boolean next){
        god=next && allowed && ClientPlayNetworking.canSend(Workshop.Request.ID);
        picker=null;
        clearAndInit();
    }
    private void take(Item item,String id,int count){
        if(god && !allowed){mode(false);return;}
        if(!god){command("give @s "+id+" "+count);return;}
        if(ClientPlayNetworking.canSend(Workshop.Request.ID)){
            ClientPlayNetworking.send(new Workshop.Request(true,-1,Identifier.of(id),count,ItemStack.EMPTY));
        }else note=tr("unavailable");
    }
    void command(String cmd){
        client.getNetworkHandler().sendChatCommand(cmd);
        close();
    }
    private void copy(String s){
        client.keyboard.setClipboard(s);
        note=tr("copied")+s;
    }
    private void confirm(String title,String description,Runnable action){
        var c=client;
        c.setScreen(new ConfirmScreen(ok->{
            c.setScreen(this);
            if(ok) action.run();
        },Text.literal(title),Text.literal(description)));
    }
    @Override protected void init(){
        lastAllowed=allowed;
        x=width/2-146; y=height/2-105;
        cells.clear();
        search=null;
        button(268,0,24,"×",this::close);
        button(164,0,48,tr("civil"),()->mode(false)).active=god;
        var toggle=button(215,0,48,tr("god"),()->{
            if(!allowed){client.player.sendMessage(Text.literal(tr("unavailable")),false);return;}
            confirm(tr("confirm"),tr("warning"),()->mode(true));
        });
        toggle.active=!god && allowed;
        if(!allowed) toggle.setTooltip(net.minecraft.client.gui.tooltip.Tooltip.of(Text.literal(tr("unavailable"))));
        for(int i=0;i<tabs.length;i++){
            int n=i;
            button(i*49,25,47,tabs[i],()->{tab=n;picker=null;clearAndInit();}).active=i!=tab;
        }
        note=tr("permission");
        switch(tab){
            case 4,5 -> {
                note="";
                if(picker==null) picker=new PowerPicker(this,client,tab==4);
                picker.build(x,y);
            }
            case 0 -> {
                button(0,68,144,hud?tr("hudOn"):tr("hudOff"),()->{hud=!hud;save(client);clearAndInit();});
                button(148,68,144,tr("copy"),()->copy(coords(client.player.getBlockPos())));
                String[] labels={tr("night"),tr("haste"),tr("speed"),tr("fire"),tr("heal"),tr("food")};
                String[] effects={"night_vision 600 0","haste 300 1","speed 300 1","fire_resistance 300 0","regeneration 5 4","saturation 1 10"};
                for(int i=0;i<labels.length;i++){
                    int n=i;
                    button(i%2*148,96+i/2*26,144,labels[i],()->command("effect give @s minecraft:"+effects[n]+" true"));
                }
                button(0,173,292,tr("clear"),()->confirm(tr("clearTitle"),tr("clearBody"),()->command("effect clear @s")));
            }
            case 1 -> {
                note=tr("navigation");
                for(int i=0;i<5;i++) waypoint(i);
            }
            case 2 -> {
                search=addDrawableChild(new TextFieldWidget(textRenderer,x+2,y+54,288,18,Text.literal(tr("search"))));
                search.setPlaceholder(Text.literal(tr("placeholder")));
                search.setText(query);
                for(int i=0;i<36;i++){
                    int n=i;
                    cells.add(button(3+i%12*24,79+i/12*23,22,"",()->{
                        Item item=items.get(page*36+n);
                        String id=Registries.ITEM.getId(item).toString();
                        if(hasControlDown()) copy(id);
                        else take(item,id,hasShiftDown()?item.getMaxCount():1);
                    }));
                }
                prev=button(0,154,82,tr("prev"),()->{page--;refresh();});
                next=button(210,154,82,tr("next"),()->{page++;refresh();});
                search.setChangedListener(s->{query=s;page=0;filter();});
                setInitialFocus(search);
                filter();
            }
            case 3 -> {
                String[] labels={tr("day"),tr("noon"),tr("sunset"),tr("midnight"),tr("sun"),tr("rain"),tr("storm"),tr("survival"),tr("creative"),tr("adventure"),tr("spectator"),tr("clear10")};
                String[] commands={"time set day","time set noon","time set sunset","time set midnight","weather clear","weather rain","weather thunder","gamemode survival","gamemode creative","gamemode adventure","gamemode spectator","weather clear 600s"};

                for(int i=0;i<labels.length;i++){
                    int n=i;
                    button(i%3*99,63+i/3*32,94,labels[i],()->command(commands[n]));
                }
                note=tr("worldHint");
            }
        }
    }
    private void waypoint(int i){
        String[] v=data.getProperty(key(i),"").split(" ");
        boolean exists=v.length==4;
        int row=54+i*28;
        String pos=exists?v[1]+" "+v[2]+" "+v[3]:"";
        if(i<4) button(144,row,46,exists?tr("replace"):tr("record"),()->{
            Runnable write=()->{mark(client,i);clearAndInit();};
            if(exists) confirm(tr("overwrite",slotName(i)),tr("original")+pos,write);
            else write.run();
        });
        button(193,row,47,target==i?tr("stop"):tr("navigate"),()->{
            target=target==i?-1:i;
            if(target>=0){hud=true;save(client);}
            clearAndInit();
        }).active=exists;
        button(243,row,49,tr("tp"),()->confirm(tr("teleport",slotName(i)),pos+tr("safe"),()->{
            if(dimension(client).equals(v[0])) command("tp @s "+pos);
        })).active=exists && dimension(client).equals(v[0]) && pos.matches("-?[0-9]+ -?[0-9]+ -?[0-9]+");
    }
    private void filter(){
        items.clear();
        String q=query.strip().toLowerCase(Locale.ROOT);
        for(Item i:Registries.ITEM) if(i!=Items.AIR && (Registries.ITEM.getId(i).toString().contains(q)
                || i.getName().getString().toLowerCase(Locale.ROOT).contains(q))) items.add(i);
        refresh();
    }
    private void refresh(){
        for(int i=0;i<36;i++) cells.get(i).visible=page*36+i<items.size();
        prev.active=page>0;
        next.active=(page+1)*36<items.size();
        note=tr("click");
    }
    private void line(DrawContext g,String s,int dx,int dy,int color){
        g.drawTextWithShadow(textRenderer,s,x+dx,y+dy,color);
    }
    @Override public void renderBackground(DrawContext g,int mx,int my,float delta){
        g.fill(0,0,width,height,0x80051017);
        Neon.frame(g,x,y);
        int modeX=x+(god?215:164);
        g.fill(modeX,y+19,modeX+48,y+21,Neon.accent());
        g.fill(x+49*tab,y+45,x+49*tab+47,y+47,Neon.accent());
    }
    @Override public void render(DrawContext g,int mx,int my,float delta){
        super.render(g,mx,my,delta);
        line(g,tr("logo"),17,6,Neon.accent());
        line(g,textRenderer.trimToWidth(note,258),1,200,0xB0CADA);
        if(picker!=null) picker.draw(g,mx,my);
        if(tab==0) line(g,"XYZ   "+coords(client.player.getBlockPos()),2,54,0xFFFFFF);
        if(tab==1) for(int i=0;i<5;i++){
            String[] v=data.getProperty(key(i),"").split(" ");
            int row=54+i*28;
            line(g,slotName(i)+"  "+(v.length==4?v[0].replace("minecraft:",""):""),0,row,0x79F0CC);
            line(g,v.length==4?v[1]+" "+v[2]+" "+v[3]:tr("empty"),0,row+11,0xFFFFFF);
        }
        if(tab==2){
            g.drawCenteredTextWithShadow(textRenderer,items.isEmpty()?tr("noMatch"):(page+1)+" / "+((items.size()+35)/36),x+146,y+160,0xFFFFFF);
            line(g,god?tr("continuous"):tr("requires"),2,182,Neon.accent());
            Item hover=null;
            for(int i=0;i<36 && page*36+i<items.size();i++){
                var b=cells.get(i);
                var item=items.get(page*36+i);
                g.drawItem(item.getDefaultStack(),b.getX()+3,b.getY()+2);
                if(b.isHovered()) hover=item;
            }
            if(hover!=null) g.drawItemTooltip(textRenderer,hover.getDefaultStack(),mx,my);
        }
    }
    void rebuildPicker(){ clearAndInit(); }
    void slider(net.minecraft.client.gui.widget.SliderWidget widget){ addDrawableChild(widget); }
}
