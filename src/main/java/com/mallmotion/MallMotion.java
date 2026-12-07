package com.mallmotion;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(MallMotion.MOD_ID)
public class MallMotion {
    public static final String MOD_ID = "mallmotion";

    public MallMotion(IEventBus modBus) {
        ModRegistry.register(modBus);
    }
}
