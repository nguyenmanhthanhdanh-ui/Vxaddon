package com.vxaddon.addon.modules.vxdebug.data;

import net.minecraft.world.level.ChunkPos;

import java.util.HashMap;
import java.util.Map;

public class ChunkCache {
    private final Map<Long, DetectionResult> cache = new HashMap<>();

    public void update(ChunkPos chunk, DetectionResult result) {
        cache.put(chunk.toLong(), result);
    }

    public DetectionResult get(ChunkPos chunk) {
        return cache.get(chunk.toLong());
    }

    public boolean contains(ChunkPos chunk) {
        return cache.containsKey(chunk.toLong());
    }

    public void remove(ChunkPos chunk) {
        cache.remove(chunk.toLong());
    }

    public void clear() {
        cache.clear();
    }

    public int size() {
        return cache.size();
    }
}
