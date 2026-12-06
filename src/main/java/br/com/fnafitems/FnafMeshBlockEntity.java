package br.com.fnafitems;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class FnafMeshBlockEntity extends BlockEntity {
    public FnafMeshBlockEntity(BlockPos pos, BlockState state) {
        super(FnafItemsMod.MESH_BLOCK_ENTITY, pos, state);
    }
}
