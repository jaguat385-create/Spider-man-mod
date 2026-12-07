package com.acentury1800s.effect;

import com.acentury1800s.ACentury1800s;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, ACentury1800s.MOD_ID);
    public static final DeferredHolder<MobEffect, MobEffect> ASIA = EFFECTS.register("asia",
            () -> new MobEffect(MobEffectCategory.HARMFUL, 0x879447) {});
    private ModEffects() {}
}
