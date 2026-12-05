package com.vxaddon.addon.modules.vxdebug.data;

import net.minecraft.world.level.ChunkPos;

import java.util.HashMap;
import java.util.Map;

public class ChunkCache {
    private final Map<Long, DetectionResult> cache = new HashMap<>();

    public void put(ChunkPos chunk, DetectionResult result) {
        if (chunk == null || result == null) return;
        cache.put(chunk.toLong(), result.copy());
    }

    public DetectionResult get(ChunkPos chunk) {
        if (chunk == null) return null;
        return cache.get(chunk.toLong());
    }

    public boolean contains(ChunkPos chunk) {
        return chunk != null && cache.containsKey(chunk.toLong());
    }

    public void remove(ChunkPos chunk) {
        if (chunk != null) cache.remove(chunk.toLong());
    }

    public void clear() {
        cache.clear();
    }

    public int size() {
        return cache.size();
    }

    public Map<Long, DetectionResult> getAll() {
        return cache;
    }
}
