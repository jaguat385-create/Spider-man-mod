package br.com.fnafitems;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.HashMap;
import java.util.Map;

public class FnafLinks extends SavedData {
    private final Map<Long, Long> links = new HashMap<>();
    public static FnafLinks get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FnafLinks::load, FnafLinks::new, "fnaf_items_links");
    }
    public void put(BlockPos lever, BlockPos door) { links.put(lever.asLong(), door.asLong()); setDirty(); }
    public BlockPos get(BlockPos lever) {
        Long packed = links.get(lever.asLong());
        return packed == null ? null : BlockPos.of(packed);
    }
    public static FnafLinks load(CompoundTag tag) {
        FnafLinks data = new FnafLinks();
        CompoundTag entries = tag.getCompound("links");
        for (String key : entries.getAllKeys()) data.links.put(Long.parseLong(key), entries.getLong(key));
        return data;
    }
    @Override public CompoundTag save(CompoundTag tag) {
        CompoundTag entries = new CompoundTag();
        links.forEach((key, value) -> entries.putLong(Long.toString(key), value));
        tag.put("links", entries);
        return tag;
    }
}
