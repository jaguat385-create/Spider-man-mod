package com.acentury1800s.block;

import com.acentury1800s.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class ClayFilterBlock extends FallingBlock {
    public static final MapCodec<ClayFilterBlock> CODEC = simpleCodec(ClayFilterBlock::new);

    @Override
    public MapCodec<? extends FallingBlock> codec() { return CODEC; }

    public ClayFilterBlock(Properties properties) { super(properties); }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                                               Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!held.is(ModBlocks.CANTARO_COM_AGUA.get())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            ItemStack filtered = new ItemStack(ModBlocks.CANTARO_COM_AGUA_FILTRADA.get());
            if (!player.getInventory().add(filtered)) popResource(level, pos.above(), filtered);
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    public void onLand(Level level, BlockPos pos, BlockState state, BlockState replaceableState,
                          net.minecraft.world.entity.item.FallingBlockEntity fallingBlock) {
        if (!level.isClientSide) {
            popResource(level, pos, new ItemStack(ModBlocks.FILTRO_BARRO_QUEBRADO.get()));
        }
    }
}
