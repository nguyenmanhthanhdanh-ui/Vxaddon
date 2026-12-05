package com.vxaddon.addon.modules.vxdebug.data;

import net.minecraft.core.BlockPos;
import java.util.*;

public class DetectionResult {
    private final Map<DetectionType, Set<BlockPos>> results =
        new EnumMap<>(DetectionType.class);

    public void add(DetectionType type, BlockPos pos) {
        results.computeIfAbsent(type, key -> new LinkedHashSet<>())
            .add(pos.immutable());
    }

    public Set<BlockPos> getPositions(DetectionType type) {
        return Collections.unmodifiableSet(
            results.getOrDefault(type, Collections.emptySet())
        );
    }

    public Set<DetectionType> getTypes() {
        return Collections.unmodifiableSet(results.keySet());
    }

    public int getCount(DetectionType type) {
        return results.getOrDefault(type, Collections.emptySet()).size();
    }

    public int getTotalCount() {
        return results.values().stream()
            .mapToInt(Set::size)
            .sum();
    }

    public boolean isEmpty() {
        return getTotalCount() == 0;
    }

    public boolean sameAs(DetectionResult other) {
        if (other == null) return false;
        return results.equals(other.results);
    }

    public void clear() {
        results.clear();
    }
}
