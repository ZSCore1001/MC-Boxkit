package boxkit;

import net.minecraft.Bootstrap;
import net.minecraft.SharedConstants;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.BuiltinRegistries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;

public class WorkshopTest {
    public static void main(String[] args){
        SharedConstants.createGameVersion();
        Bootstrap.initialize();
        var registry=BuiltinRegistries.createWrapperLookup().getWrapperOrThrow(RegistryKeys.ENCHANTMENT);
        var silk=registry.getOrThrow(Enchantments.SILK_TOUCH);
        var fortune=registry.getOrThrow(Enchantments.FORTUNE);
        var food=new ItemStack(Items.APPLE,12);
        food.set(DataComponentTypes.CUSTOM_NAME,Text.literal("test"));
        var result=Workshop.enchanted(Workshop.enchanted(food,silk,1),fortune,3);
        assert result.getCount()==12 && result.getName().getString().equals("test");
        assert result.getEnchantments().getLevel(fortune)==3;
        assert result.getEnchantments().getLevel(silk)==1;
        assert !food.hasEnchantments();
        var changed=Workshop.enchanted(result,fortune,2);
        assert changed.getEnchantments().getLevel(fortune)==2;
        assert changed.getEnchantments().getLevel(silk)==1;
        var pick=new ItemStack(Items.DIAMOND_PICKAXE);
        pick.setDamage(100);
        assert Workshop.enchanted(pick,fortune,2).getDamage()==100;
        System.out.println("Workshop checks passed");
    }
}
