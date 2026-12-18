package boxkit;

final class Levels {
    static int cost(boolean god,int base,int level){
        return god?0:Math.max(1,base)*level;
    }
    static int fromSlider(double position,int max){
        return 1+(int)Math.round(Math.clamp(position,0.0,1.0)*(max-1));
    }

    static String effect(String id,int seconds,int level){
        if(level<1 || level>256) throw new IllegalArgumentException("Invalid effect level");
        return "effect give @s "+id+" "+seconds+" "+(level-1)+" true";
    }
}
