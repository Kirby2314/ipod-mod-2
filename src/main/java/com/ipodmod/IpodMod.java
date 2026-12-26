package com.ipodmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class IpodMod implements ModInitializer {
    public static Runnable openScreen = () -> {};

    @Override
    public void onInitialize() {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("ipod", "ipod"));
        Item ipod = Registry.register(BuiltInRegistries.ITEM, key,
            new Item(new Item.Properties().stacksTo(1).setId(key)) {
                @Override
                public InteractionResult use(Level level, Player player, InteractionHand hand) {
                    if (level.isClientSide()) openScreen.run();
                    return InteractionResult.SUCCESS;
                }
            });
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(tab -> tab.accept(ipod));
    }
}
