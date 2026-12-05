package legacyconnector.v1_12_2.net.minecraft.creativetab;

import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.Test;

class CreativeTabsTest {
    @Test
    void iconAccessorsUseTheLegacyCreateIconOverride() {
        ItemStack icon = new ItemStack(new Item());
        CreativeTabs tab = new CreativeTabs("icon_test") {
            @Override
            public ItemStack createIcon() {
                return icon;
            }
        };

        assertSame(icon, tab.getTabIconItem());
        assertSame(icon, tab.getIconItemStack());
        assertSame(icon, tab.getIcon());
    }
}
