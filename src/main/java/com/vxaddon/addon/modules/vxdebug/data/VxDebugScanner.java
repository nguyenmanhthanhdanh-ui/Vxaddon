package com.vxaddon.addon.modules.vxdebug.scanner;

import com.vxaddon.addon.modules.vxdebug.data.ChunkCache;
import com.vxaddon.addon.modules.vxdebug.data.DetectionResult;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

public class VxDebugScanner {
    private final ChunkCache cache = new ChunkCache();

    private final VineScanner vine = new VineScanner();
    private final KelpScanner kelp = new KelpScanner();
    private final BeehiveScanner beehive = new BeehiveScanner();
    private final LlamaScanner llama = new LlamaScanner();
    private final PillagerScanner pillager = new PillagerScanner();
    private final DripstoneScanner dripstone = new DripstoneScanner();

    public void scanChunk(Level world, ChunkPos chunk) {
        if (world == null || cache.contains(chunk)) return;

        DetectionResult result = new DetectionResult();

        merge(result, vine.scan(world, chunk.x, chunk.z));
        merge(result, kelp.scan(world, chunk.x, chunk.z));
        merge(result, beehive.scan(world, chunk.x, chunk.z));
        merge(result, llama.scan(world, chunk.x, chunk.z));
        merge(result, pillager.scan(world, chunk.x, chunk.z));
        merge(result, dripstone.scan(world, chunk.x, chunk.z));

        cache.update(chunk, result);
    }

    private void merge(DetectionResult target, DetectionResult source) {
        for (var type : source.getTypes()) {
            for (var pos : source.getPositions(type)) {
                target.add(type, pos);
            }
        }
    }

    public DetectionResult getResult(ChunkPos chunk) {
        return cache.get(chunk);
    }

    public ChunkCache getCache() {
        return cache;
    }

    public void clear() {
        cache.clear();
    }
}
