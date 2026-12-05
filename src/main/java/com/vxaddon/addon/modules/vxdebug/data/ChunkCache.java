
package com.vxaddon.addon.modules.vxdebug.data;

import net.minecraft.world.level.ChunkPos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ChunkCache {

    private final Map<Long, DetectionResult> cache = new HashMap<>();

    // Lưu kết quả quét của chunk
    public void put(ChunkPos chunk, DetectionResult result) {
        if (chunk == null || result == null) return;

        cache.put(chunk.toLong(), result.copy());
    }

    // Cập nhật cache
    public void update(ChunkPos chunk, DetectionResult result) {
        put(chunk, result);
    }

    // Lấy kết quả của chunk
    public DetectionResult get(ChunkPos chunk) {
        if (chunk == null) return null;

        return cache.get(chunk.toLong());
    }

    // Kiểm tra chunk đã có cache chưa
    public boolean contains(ChunkPos chunk) {
        if (chunk == null) return false;

        return cache.containsKey(chunk.toLong());
    }

    // Xóa cache của một chunk
    public void remove(ChunkPos chunk) {
        if (chunk == null) return;

        cache.remove(chunk.toLong());
    }

    // Lấy danh sách ID các chunk đã lưu
    public Set<Long> getCachedChunks() {
        return new HashSet<>(cache.keySet());
    }

    // Xóa cache ngoài danh sách chunk đang hoạt động
    public void removeOutside(Set<Long> activeChunks) {
        if (activeChunks == null) return;

        cache.keySet().removeIf(
            key -> !activeChunks.contains(key)
        );
    }

    // Xóa toàn bộ cache
    public void clear() {
        cache.clear();
    }

    // Số chunk đang được lưu
    public int size() {
        return cache.size();
    }

    // Lấy toàn bộ dữ liệu cache
    public Map<Long, DetectionResult> getAll() {
        return cache;
    }
}
