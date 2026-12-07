package com.acentury1800s;

import com.acentury1800s.registry.ModBlocks;
import com.acentury1800s.effect.ModEffects;
import com.acentury1800s.worldgen.ModWorldgen;
import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import net.neoforged.bus.api.IEventBus;
import org.slf4j.Logger;

@Mod(ACentury1800s.MOD_ID)
public final class ACentury1800s {
    public static final String MOD_ID = "acentury1800s";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ACentury1800s(IEventBus modBus) {
        ModEffects.EFFECTS.register(modBus);
        ModBlocks.BLOCKS.register(modBus);
        ModBlocks.ITEMS.register(modBus);
        ModBlocks.TABS.register(modBus);
        ModWorldgen.FEATURES.register(modBus);
        LOGGER.info("A Century of the 1800s carregado.");
    }
}
