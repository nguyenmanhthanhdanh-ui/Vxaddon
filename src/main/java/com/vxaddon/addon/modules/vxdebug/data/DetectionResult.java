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

    // API tương thích với VxDebugRenderer và VxDebugScanner
    public Set<DetectionType> getTypes() {
        return results.keySet();
    }

    public Set<BlockPos> getPositions(DetectionType type) {
        return get(type);
    }

    public int getTotalCount() {
        return size();
    }

    public Set<BlockPos> get(DetectionType type) {
        return results.getOrDefault(type, Set.of());
    }

    public Map<DetectionType, Set<BlockPos>> getAll() {
        return results;
    }

    public boolean isEmpty() {
        return size() == 0;
    }

    public int size() {
        int count = 0;
        for (Set<BlockPos> positions : results.values()) {
            count += positions.size();
        }
        return count;
    }

    public void clear() {
        for (Set<BlockPos> positions : results.values()) {
            positions.clear();
        }
    }

    public void merge(DetectionResult other) {
        if (other == null) return;

        for (DetectionType type : DetectionType.values()) {
            results.get(type).addAll(other.getPositions(type));
        }
    }

    public DetectionResult copy() {
        DetectionResult copy = new DetectionResult();
        copy.merge(this);
        return copy;
    }
}
