package br.com.moddetestes.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class FiltroBarroBlock extends Block {
    // Hitbox reproduzida a partir dos quatro volumes do osso "Hitbox" do Blockbench.
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0D, 0.0D, 1.0D, 15.0D, 3.0D, 15.0D),
            Block.box(2.0D, 3.0D, 2.0D, 14.0D, 8.0D, 14.0D),
            Block.box(1.5D, 7.5D, 1.5D, 14.5D, 16.5D, 14.5D),
            Block.box(2.5D, 9.5D, 2.5D, 13.5D, 18.5D, 13.5D)
    );

    public FiltroBarroBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
