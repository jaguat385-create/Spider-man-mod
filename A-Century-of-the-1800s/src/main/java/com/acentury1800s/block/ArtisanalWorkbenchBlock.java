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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class ArtisanalWorkbenchBlock extends Block {
    public static final BooleanProperty HAS_SOIL = BooleanProperty.create("has_soil");
    public static final BooleanProperty CLAY_READY = BooleanProperty.create("clay_ready");
    public static final BooleanProperty HAS_CACTUS = BooleanProperty.create("has_cactus");
    public static final BooleanProperty HAS_BROKEN_FILTER = BooleanProperty.create("has_broken_filter");

    public ArtisanalWorkbenchBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HAS_SOIL, false).setValue(CLAY_READY, false)
                .setValue(HAS_CACTUS, false).setValue(HAS_BROKEN_FILTER, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HAS_SOIL, CLAY_READY, HAS_CACTUS, HAS_BROKEN_FILTER);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;

        if (!state.getValue(HAS_SOIL) && !state.getValue(HAS_CACTUS) && !state.getValue(HAS_BROKEN_FILTER)
                && held.is(ModBlocks.TERRA_SECA_ITEM.get())) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            level.setBlock(pos, state.setValue(HAS_SOIL, true), 3);
            return ItemInteractionResult.SUCCESS;
        }
        if (state.getValue(HAS_SOIL) && !state.getValue(CLAY_READY) && held.is(ModBlocks.CANTARO_COM_AGUA.get())) {
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
                give(player, level, pos, new ItemStack(ModBlocks.CANTARO_VAZIO.get()));
            }
            level.setBlock(pos, state.setValue(CLAY_READY, true), 3);
            return ItemInteractionResult.SUCCESS;
        }
        if (!state.getValue(HAS_SOIL) && !state.getValue(HAS_CACTUS) && !state.getValue(HAS_BROKEN_FILTER)
                && (held.is(ModBlocks.MANDACARU_ITEM.get()) || held.is(ModBlocks.XIQUE_XIQUE_ITEM.get()))) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            level.setBlock(pos, state.setValue(HAS_CACTUS, true), 3);
            return ItemInteractionResult.SUCCESS;
        }
        if (state.getValue(HAS_CACTUS) && held.is(ModBlocks.CANTARO_VAZIO.get()) && hasHeat(level, pos)) {
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
                give(player, level, pos, new ItemStack(ModBlocks.CANTARO_COM_AGUA.get()));
            }
            level.setBlock(pos, state.setValue(HAS_CACTUS, false), 3);
            return ItemInteractionResult.SUCCESS;
        }
        if (!state.getValue(HAS_SOIL) && !state.getValue(HAS_CACTUS) && !state.getValue(HAS_BROKEN_FILTER)
                && held.is(ModBlocks.FILTRO_BARRO_QUEBRADO.get())) {
            if (!player.getAbilities().instabuild) held.shrink(1);
            level.setBlock(pos, state.setValue(HAS_BROKEN_FILTER, true), 3);
            return ItemInteractionResult.SUCCESS;
        }
        if (state.getValue(HAS_BROKEN_FILTER) && held.is(ModBlocks.CANTARO_COM_AGUA_NASCENTE.get())) {
            if (countBarro(player) < 5) return ItemInteractionResult.FAIL;
            if (!player.getAbilities().instabuild) {
                consumeBarro(player, 5);
                held.shrink(1);
                give(player, level, pos, new ItemStack(ModBlocks.FILTRO_BARRO_ITEM.get()));
            }
            level.setBlock(pos, state.setValue(HAS_BROKEN_FILTER, false), 3);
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

    private static boolean hasHeat(Level level, BlockPos pos) {
        for (BlockPos check : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            BlockState state = level.getBlockState(check);
            if (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE) || state.is(Blocks.LAVA)
                    || (state.getBlock() instanceof CampfireBlock && state.getValue(CampfireBlock.LIT))) return true;
        }
        return false;
    }

    private static int countBarro(Player player) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModBlocks.BARRO_ITEM.get())) count += stack.getCount();
        }
        return count;
    }

    private static void consumeBarro(Player player, int amount) {
        for (int i = 0; i < player.getInventory().getContainerSize() && amount > 0; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(ModBlocks.BARRO_ITEM.get())) {
                int take = Math.min(amount, stack.getCount());
                stack.shrink(take);
                amount -= take;
            }
        }
    }

    private static void give(Player player, Level level, BlockPos pos, ItemStack stack) {
        if (!player.getInventory().add(stack)) popResource(level, pos.above(), stack);
    }
}
