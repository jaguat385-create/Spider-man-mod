package com.acentury1800s.block;

import com.acentury1800s.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class ArtisanalWorkbenchBlock extends Block {
    public static final BooleanProperty HAS_SOIL = BooleanProperty.create("has_soil");
    public static final BooleanProperty CLAY_READY = BooleanProperty.create("clay_ready");

    public ArtisanalWorkbenchBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HAS_SOIL, false).setValue(CLAY_READY, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAS_SOIL, CLAY_READY);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                                           Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;

        if (!state.getValue(HAS_SOIL) && held.is(ModBlocks.TERRA_SECA_ITEM.get())) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            level.setBlock(pos, state.setValue(HAS_SOIL, true), 3);
            return ItemInteractionResult.SUCCESS;
        }

        if (state.getValue(HAS_SOIL) && !state.getValue(CLAY_READY)
                && held.is(ModBlocks.CANTARO_COM_AGUA.get())) {
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
                ItemStack emptyJug = new ItemStack(ModBlocks.CANTARO_VAZIO.get());
                if (!player.getInventory().add(emptyJug)) popResource(level, pos.above(), emptyJug);
            }
            level.setBlock(pos, state.setValue(CLAY_READY, true), 3);
            return ItemInteractionResult.SUCCESS;
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (!state.getValue(CLAY_READY)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            popResource(level, pos.above(), new ItemStack(ModBlocks.BARRO_ITEM.get()));
            level.setBlock(pos, state.setValue(HAS_SOIL, false).setValue(CLAY_READY, false), 3);
        }
        return InteractionResult.SUCCESS;
    }

}
