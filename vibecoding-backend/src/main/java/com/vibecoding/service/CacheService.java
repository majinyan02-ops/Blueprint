package com.vibecoding.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.vibecoding.util.JsonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 生成结果缓存服务
 *
 * 缓存策略：
 * - MD5 精确指纹作为缓存 key（精确匹配）
 * - SimHash 近似指纹用于模糊查找（相似需求复用缓存）
 * - 按生成类型（PARSE/DATABASE/APIDOC/ERDIAGRAM/CODEGEN）分别缓存
 * - 持久化到本地文件系统，重启不丢失
 *
 * 查找流程：
 * 1. 先用 MD5 精确匹配（完全相同的需求）
 * 2. 未命中则用 SimHash 近似匹配（相似的需求，汉明距离 <= 3）
 * 3. 都未命中则返回 null，需要调用 AI 生成
 */
@Slf4j
@Service
public class CacheService {

    /** 缓存目录 */
    private static final String CACHE_DIR = "cache";

    /** 缓存过期时间（24小时） */
    private static final long CACHE_EXPIRE_MS = 24 * 60 * 60 * 1000L;

    /** SimHash 近似匹配的汉明距离阈值 */
    private static final int SIMHASH_THRESHOLD = 3;

    /** 内存缓存（加速读取） */
    private final Map<String, CacheEntry> memoryCache = new ConcurrentHashMap<>();

    /** SimHash 索引：type -> List<SimHashEntry>，用于近似查找 */
    private final Map<String, List<SimHashEntry>> simHashIndex = new ConcurrentHashMap<>();

    @Autowired
    private RequirementDiffService diffService;

    public CacheService() {
        initCacheDir();
        log.info("CacheService initialized, cache dir: {}", CACHE_DIR);
    }

    // ============ 缓存操作 ============

    /**
     * 写入缓存
     *
     * @param fingerprint 需求指纹（MD5）
     * @param type        生成类型（PARSE, DATABASE, APIDOC, ERDIAGRAM, CODEGEN）
     * @param data        缓存数据
     */
    public void put(String fingerprint, String type, Object data) {
        String key = buildKey(fingerprint, type);
        CacheEntry entry = new CacheEntry(data, System.currentTimeMillis());
        memoryCache.put(key, entry);
        persistToFile(key, entry);
        log.debug("Cache put: key={}, type={}", key, type);
    }

    /**
     * 写入模块级缓存
     *
     * @param fingerprint 需求指纹
     * @param type        生成类型
     * @param moduleName  模块名称
     * @param data        模块数据
     */
    public void putModule(String fingerprint, String type, String moduleName, Object data) {
        String key = buildModuleKey(fingerprint, type, moduleName);
        CacheEntry entry = new CacheEntry(data, System.currentTimeMillis());
        memoryCache.put(key, entry);
        persistToFile(key, entry);
        log.debug("Cache put module: key={}, module={}", key, moduleName);
    }

    /**
     * 读取缓存
     *
     * @param fingerprint 需求指纹
     * @param type        生成类型
     * @return 缓存数据，未命中返回 null
     */
    public <T> T get(String fingerprint, String type, Class<T> clazz) {
        String key = buildKey(fingerprint, type);
        CacheEntry entry = getEntry(key);
        if (entry != null && !isExpired(entry)) {
            return JsonUtil.fromJson(JsonUtil.toJson(entry.data), clazz);
        }
        return null;
    }

    /**
     * 读取模块级缓存
     *
     * @param fingerprint 需求指纹
     * @param type        生成类型
     * @param moduleName  模块名称
     * @return 缓存数据，未命中返回 null
     */
    public <T> T getModule(String fingerprint, String type, String moduleName, Class<T> clazz) {
        String key = buildModuleKey(fingerprint, type, moduleName);
        CacheEntry entry = getEntry(key);
        if (entry != null && !isExpired(entry)) {
            return JsonUtil.fromJson(JsonUtil.toJson(entry.data), clazz);
        }
        return null;
    }

    /**
     * 检查缓存是否存在且未过期
     */
    public boolean exists(String fingerprint, String type) {
        String key = buildKey(fingerprint, type);
        CacheEntry entry = getEntry(key);
        return entry != null && !isExpired(entry);
    }

    /**
     * 删除指定类型的缓存
     */
    public void evict(String fingerprint, String type) {
        String key = buildKey(fingerprint, type);
        memoryCache.remove(key);
        deleteFile(key);
        log.debug("Cache evict: key={}", key);
    }

    /**
     * 写入缓存（同时记录 SimHash 索引）
     */
    public void put(String fingerprint, String type, Object data, String originalText) {
        String key = buildKey(fingerprint, type);
        CacheEntry entry = new CacheEntry(data, System.currentTimeMillis());
        memoryCache.put(key, entry);
        persistToFile(key, entry);

        // 建立 SimHash 索引（用于后续近似查找）
        if (originalText != null && !originalText.isEmpty()) {
            long simHashValue = diffService.simHash(originalText);
            SimHashEntry simEntry = new SimHashEntry(simHashValue, fingerprint, type);
            simHashIndex.computeIfAbsent(type, k -> new ArrayList<>()).add(simEntry);
            log.debug("Cache put with SimHash: key={}, simHash={}, type={}", key, diffService.simHashToHex(simHashValue), type);
        }
    }

    /**
     * 通过 SimHash 近似查找缓存
     *
     * 当 MD5 精确匹配未命中时，使用 SimHash 查找相似需求的缓存
     * 原理：计算当前需求的 SimHash，遍历索引找到汉明距离 <= 阈值的最相似缓存
     *
     * @param originalText 原始需求文本
     * @param type         生成类型
     * @param clazz        返回类型
     * @return 最相似的缓存数据，未找到返回 null
     */
    public <T> T findBySimilarity(String originalText, String type, Class<T> clazz) {
        long currentHash = diffService.simHash(originalText);
        List<SimHashEntry> entries = simHashIndex.get(type);

        if (entries == null || entries.isEmpty()) {
            return null;
        }

        // 找到汉明距离最小的缓存
        SimHashEntry bestMatch = null;
        int minDistance = Integer.MAX_VALUE;

        for (SimHashEntry entry : entries) {
            int distance = diffService.hammingDistance(currentHash, entry.simHash);
            if (distance < minDistance) {
                minDistance = distance;
                bestMatch = entry;
            }
        }

        // 汉明距离 <= 阈值，认为足够相似
        if (bestMatch != null && minDistance <= SIMHASH_THRESHOLD) {
            log.info("SimHash approximate match found! distance={}, simHash={}, bestSimHash={}",
                    minDistance,
                    diffService.simHashToHex(currentHash),
                    diffService.simHashToHex(bestMatch.simHash));

            // 用最佳匹配的 MD5 指纹去读取缓存
            return get(bestMatch.fingerprint, type, clazz);
        }

        log.debug("SimHash no similar cache found, min distance={}", minDistance);
        return null;
    }

    /**
     * 清除所有缓存
     */
    public void clearAll() {
        memoryCache.clear();
        simHashIndex.clear();
        File dir = new File(CACHE_DIR);
        if (dir.exists()) {
            for (File file : dir.listFiles()) {
                file.delete();
            }
        }
        log.info("All cache cleared");
    }

    // ============ 内部方法 ============

    private String buildKey(String fingerprint, String type) {
        return fingerprint + "_" + type;
    }

    private String buildModuleKey(String fingerprint, String type, String moduleName) {
        return fingerprint + "_" + type + "_module_" + moduleName;
    }

    private CacheEntry getEntry(String key) {
        // 先查内存缓存
        CacheEntry entry = memoryCache.get(key);
        if (entry != null) {
            return entry;
        }
        // 再查文件缓存
        entry = loadFromFile(key);
        if (entry != null) {
            memoryCache.put(key, entry);
        }
        return entry;
    }

    private boolean isExpired(CacheEntry entry) {
        return System.currentTimeMillis() - entry.timestamp > CACHE_EXPIRE_MS;
    }

    private void initCacheDir() {
        File dir = new File(CACHE_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
    }

    private void persistToFile(String key, CacheEntry entry) {
        try {
            Path path = Paths.get(CACHE_DIR, key + ".json");
            String json = JsonUtil.toJson(entry);
            Files.write(path, json.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            log.warn("Failed to persist cache to file: key={}", key, e);
        }
    }

    private CacheEntry loadFromFile(String key) {
        try {
            Path path = Paths.get(CACHE_DIR, key + ".json");
            if (!Files.exists(path)) {
                return null;
            }
            String json = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            return JsonUtil.fromJson(json, CacheEntry.class);
        } catch (IOException e) {
            log.warn("Failed to load cache from file: key={}", key, e);
            return null;
        }
    }

    private void deleteFile(String key) {
        try {
            Path path = Paths.get(CACHE_DIR, key + ".json");
            Files.deleteIfExists(path);
        } catch (IOException e) {
            log.warn("Failed to delete cache file: key={}", key, e);
        }
    }

    /**
     * 缓存条目
     */
    public static class CacheEntry {
        private Object data;
        private long timestamp;

        public CacheEntry() {}

        public CacheEntry(Object data, long timestamp) {
            this.data = data;
            this.timestamp = timestamp;
        }

        public Object getData() { return data; }
        public void setData(Object data) { this.data = data; }
        public long getTimestamp() { return timestamp; }
        public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    }

    /**
     * SimHash 索引条目
     * 用于近似查找：记录 SimHash 指纹和对应的 MD5 缓存 key
     */
    public static class SimHashEntry {
        /** SimHash 指纹值（64位 long） */
        private long simHash;
        /** 对应的 MD5 精确指纹（缓存文件名） */
        private String fingerprint;
        /** 生成类型 */
        private String type;

        public SimHashEntry(long simHash, String fingerprint, String type) {
            this.simHash = simHash;
            this.fingerprint = fingerprint;
            this.type = type;
        }

        public long getSimHash() { return simHash; }
        public String getFingerprint() { return fingerprint; }
        public String getType() { return type; }
    }
}
