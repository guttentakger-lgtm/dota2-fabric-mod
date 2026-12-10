package com.dota2mc.item;

import com.dota2mc.Dota2Mod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.function.Function;

public class ModItems {
    public static final Item BLINK_DAGGER = registerItem("blink_dagger", BlinkDaggerItem::new, new Item.Properties().stacksTo(1));
    public static final Item BLACK_KING_BAR = registerItem("black_king_bar", BlackKingBarItem::new, new Item.Properties().stacksTo(1));
    public static final Item SKILL_Q = registerItem("skill_q", props -> new HeroSkillItem(props, 1), new Item.Properties().stacksTo(1));
    public static final Item SKILL_W = registerItem("skill_w", props -> new HeroSkillItem(props, 2), new Item.Properties().stacksTo(1));
    public static final Item SKILL_R = registerItem("skill_r", props -> new HeroSkillItem(props, 3), new Item.Properties().stacksTo(1));

    private static Item registerItem(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Dota2Mod.MOD_ID, name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item item = factory.apply(properties.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
            entries.accept(BLINK_DAGGER);
            entries.accept(BLACK_KING_BAR);
            entries.accept(SKILL_Q);
            entries.accept(SKILL_W);
            entries.accept(SKILL_R);
        });
    }
}
