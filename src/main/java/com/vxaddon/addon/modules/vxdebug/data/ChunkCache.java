package com.vxaddon.addon.modules.vxdebug.data;

import net.minecraft.world.level.ChunkPos;
import java.util.*;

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

    public void removeOutside(Set<Long> activeChunks) {
        cache.keySet().removeIf(key -> !activeChunks.contains(key));
    }

    public Set<Long> getCachedChunks() {
        return new HashSet<>(cache.keySet());
    }

    public void clear() {
        cache.clear();
    }

    public int size() {
        return cache.size();
    }
}
