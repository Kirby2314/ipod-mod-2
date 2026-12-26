package com.ipodmod;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

public class IpodClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        IpodMod.openScreen = () -> Minecraft.getInstance().gui.setScreen(new IpodScreen());
    }
}
