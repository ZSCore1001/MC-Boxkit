package boxkit;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

final class Neon extends ButtonWidget {
    static int accent(){return BoxKit.god?0xFFFFC761:0xFF4DF5FA;}
    static int tint(){return BoxKit.god?0xFF402B17:0xFF083344;}
    Neon(int x,int y,int w,String label,Runnable action){
        super(x,y,w,20,Text.literal(label),button->action.run(),DEFAULT_NARRATION_SUPPLIER);
    }
    static void plate(DrawContext g,int x,int y,int w,int color,int edge){
        g.fill(x+2,y,x+w-2,y+20,edge);
        g.fill(x,y+2,x+w,y+18,edge);
        g.fill(x+2,y+1,x+w-2,y+19,color);
        g.fill(x+1,y+2,x+w-1,y+18,color);
    }
    @Override protected void renderWidget(DrawContext g,int mx,int my,float delta){
        int x=getX(),y=getY(),w=getWidth();
        boolean hot=active && isSelected();
        int edge=hot?accent():active?0xFF28506B:0xFF192F43;
        plate(g,x,y,w,hot?tint():active?0xFF0E2135:0xFF0A1726,edge);
        if(hot) g.fill(x,y+6,x+2,y+14,accent());
        drawMessage(g,MinecraftClient.getInstance().textRenderer,hot?accent():active?0xFFE0F7FF:0xFF8196AA);
    }
    static void frame(DrawContext g,int x,int y){
        int a=accent();
        g.fillGradient(x-10,y-9,x+302,y+219,0xFC071524,0xFE040A18);
        for(int i=0;i<310;i+=12) g.fill(x-9+i,y-8,x-8+i,y+218,0x112EABD7);
        for(int i=0;i<225;i+=12) g.fill(x-9,y-8+i,x+301,y-7+i,0x112EABD7);
        g.drawBorder(x-10,y-9,312,228,0xFF23506A);
        for(int dx:new int[]{-10,301}) for(int dy:new int[]{-9,218}){
            int l=x+dx-(dx>0?15:0),t=y+dy-(dy>0?10:0);
            g.fill(l,y+dy,l+16,y+dy+1,a);
            g.fill(x+dx,t,x+dx+1,t+11,a);
        }
        g.fill(x,y+22,x+292,y+23,0xFF24506B);
        for(int i=0;i<3;i++) g.fill(x+2+i*4,y+4+i*2,x+4+i*4,y+16,a);
        for(int i=0;i<6;i++) g.fill(x+263+i*5,y+205,x+266+i*5,y+208,i<4?a:0xFF345067);
    }
}
