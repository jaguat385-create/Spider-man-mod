package com.acentury1800s.item;

import com.acentury1800s.registry.ModBlocks;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.world.effect.MobEffect;

public final class EffectDrinkItem extends Item {
    private final DeferredHolder<MobEffect, MobEffect> effect;
    public EffectDrinkItem(Properties properties, DeferredHolder<MobEffect, MobEffect> effect) {
        super(properties);
        this.effect = effect;
    }
    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (entity instanceof Player player && !level.isClientSide) {
            if (effect != null) player.addEffect(new MobEffectInstance(effect, 20 * 45, 0));
            if (!player.getAbilities().instabuild) {
                ItemStack emptyJug = new ItemStack(ModBlocks.CANTARO_VAZIO.get());
                if (!player.getInventory().add(emptyJug)) player.drop(emptyJug, false);
            }
        }
        return result;
    }
}
