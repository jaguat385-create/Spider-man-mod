package com.acentury1800s.worldgen;

import com.acentury1800s.ACentury1800s;
import com.acentury1800s.worldgen.feature.RiverClayFeature;
import com.acentury1800s.worldgen.feature.SpringSourceFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModWorldgen {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, ACentury1800s.MOD_ID);
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> RIVER_CLAY =
            FEATURES.register("river_clay", () -> new RiverClayFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> SPRING_SOURCE =
            FEATURES.register("spring_source", () -> new SpringSourceFeature(NoneFeatureConfiguration.CODEC));
    private ModWorldgen() {}
}
