package com.vxaddon.addon.modules.vxdebug.data;

import net.minecraft.core.BlockPos;

import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class DetectionResult {
    private final Map<DetectionType, Set<BlockPos>> results =
        new EnumMap<>(DetectionType.class);

    public DetectionResult() {
        for (DetectionType type : DetectionType.values()) {
            results.put(type, new LinkedHashSet<>());
        }
    }

    public void add(DetectionType type, BlockPos pos) {
        if (type == null || pos == null) return;
        results.get(type).add(pos.immutable());
    }

    public Set<BlockPos> get(DetectionType type) {
        return results.get(type);
    }

    public Map<DetectionType, Set<BlockPos>> getAll() {
        return results;
    }

    public boolean isEmpty() {
        for (Set<BlockPos> positions : results.values()) {
            if (!positions.isEmpty()) return false;
        }
        return true;
    }

    public int size() {
        int size = 0;
        for (Set<BlockPos> positions : results.values()) {
            size += positions.size();
        }
        return size;
    }

    public void clear() {
        for (Set<BlockPos> positions : results.values()) {
            positions.clear();
        }
    }

    public void merge(DetectionResult other) {
        if (other == null) return;

        for (DetectionType type : DetectionType.values()) {
            results.get(type).addAll(other.get(type));
        }
    }

    public DetectionResult copy() {
        DetectionResult copy = new DetectionResult();
        copy.merge(this);
        return copy;
    }
}
