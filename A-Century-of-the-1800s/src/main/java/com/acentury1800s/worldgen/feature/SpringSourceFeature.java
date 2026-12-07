package com.acentury1800s.worldgen.feature;

import com.acentury1800s.registry.ModBlocks;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class SpringSourceFeature extends Feature<NoneFeatureConfiguration> {
    public SpringSourceFeature(Codec<NoneFeatureConfiguration> codec) { super(codec); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos origin = context.origin();
        for (int attempt = 0; attempt < 24; attempt++) {
            int x = origin.getX() + context.random().nextInt(16) - 8;
            int z = origin.getZ() + context.random().nextInt(16) - 8;
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
            BlockPos ground = new BlockPos(x, y, z);
            if ((level.getBlockState(ground).is(BlockTags.DIRT) || level.getBlockState(ground).is(BlockTags.SAND))
                    && touchesWater(level, ground)) {
                return level.setBlock(ground, ModBlocks.NASCENTE.get().defaultBlockState(), 2);
            }
        }
        return false;
    }

    private static boolean touchesWater(LevelReader level, BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (level.getFluidState(pos.relative(direction)).is(FluidTags.WATER)
                    || level.getFluidState(pos.above().relative(direction)).is(FluidTags.WATER)) return true;
        }
        return level.getFluidState(pos.below()).is(FluidTags.WATER);
    }
}
