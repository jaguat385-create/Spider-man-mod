package com.acentury1800s.block;

import com.acentury1800s.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class SpringWaterBlock extends Block {
    public SpringWaterBlock(Properties properties) { super(properties); }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                                               Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!held.is(ModBlocks.CANTARO_VAZIO.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            ItemStack filled = new ItemStack(ModBlocks.CANTARO_COM_AGUA_NASCENTE.get());
            if (!player.getInventory().add(filled)) popResource(level, pos.above(), filled);
        }
        return ItemInteractionResult.SUCCESS;
    }
}
