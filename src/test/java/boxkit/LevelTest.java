package boxkit;

public class LevelTest {
    public static void main(String[] args){
        assert Levels.cost(false,4,3)==12;
        assert Levels.cost(true,4,3)==0;
        assert Levels.cost(false,1,1)==1;
        for(int max=1;max<=256;max++){
            assert Levels.fromSlider(-1,max)==1;
            assert Levels.fromSlider(2,max)==max;
            for(int level=1;level<=max;level++){
                double position=max==1?1:(level-1.0)/(max-1);
                assert Levels.fromSlider(position,max)==level;
            }
        }
        for(int level=1;level<=256;level++)
            assert Levels.effect("minecraft:speed",300,level)
                .equals("effect give @s minecraft:speed 300 "+(level-1)+" true");
        for(int bad:new int[]{0,257}){
            try{Levels.effect("minecraft:haste",60,bad);throw new AssertionError();}
            catch(IllegalArgumentException expected){}
        }
        System.out.println("All level checks passed");
    }
}
