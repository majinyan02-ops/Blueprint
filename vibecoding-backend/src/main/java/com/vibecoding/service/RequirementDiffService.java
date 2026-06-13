package com.vibecoding.service;

import com.vibecoding.model.dto.ParsedRequirement;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 需求差异分析服务
 *
 * 核心功能：
 * 1. SimHash 局部敏感哈希 - 将文本映射为固定长度的二进制指纹，相似文本的指纹只有少量位不同
 * 2. 汉明距离 - 快速计算两个 SimHash 指纹的相似程度（不同位的数量）
 * 3. 模块级 Diff - 识别新增/删除/修改/未变化的模块
 * 4. MD5 精确指纹 - 用于缓存 key（精确匹配场景）
 *
 * SimHash 原理（面向 Java 开发者）：
 * - 类似于把文本的每个特征（关键词）当成一个"投票人"
 * - 每个投票人对 64 个位置投 +1 或 -1 票
 * - 最终每个位置：票数 > 0 记为 1，否则记为 0
 * - 结果就是一个 64 位的二进制指纹
 * - 两个指纹的汉明距离（不同位的数量）越小，文本越相似
 */
@Slf4j
@Service
public class RequirementDiffService {

    /** SimHash 指纹位数 */
    private static final int SIMHASH_BITS = 64;

    /** 汉明距离阈值：小于等于此值认为需求足够相似，可以使用缓存 */
    private static final int HAMMING_DISTANCE_THRESHOLD = 3;

    /** 相似度阈值：超过此值认为模块内容基本相同 */
    private static final double SIMILARITY_THRESHOLD = 0.90;

    /** 中文分词正则：匹配中文字符序列和英文单词 */
    private static final Pattern TOKEN_PATTERN = Pattern.compile(
            "[\\u4e00-\\u9fa5]{2,}|\\w+"
    );

    // ==================== SimHash 指纹 ====================

    /**
     * 计算文本的 SimHash 指纹
     *
     * 步骤：
     * 1. 分词：把文本拆成一个个关键词
     * 2. 特征提取：对每个关键词计算 hash
     * 3. 加权：根据 hash 值对 64 个位进行 +1/-1 加权
     * 4. 降维：每个位 > 0 记为 1，否则记为 0
     * 5. 输出：64 位 long 型指纹
     *
     * @param text 输入文本
     * @return 64 位 SimHash 指纹（long 型）
     */
    public long simHash(String text) {
        if (text == null || text.isEmpty()) return 0L;

        // 第一步：分词
        List<String> tokens = tokenize(text);
        if (tokens.isEmpty()) return 0L;

        // 第二步：初始化 64 位的累加器（相当于 64 个投票箱）
        int[] weights = new int[SIMHASH_BITS];

        // 第三步：每个关键词对 64 个位进行投票
        for (String token : tokens) {
            int hash = hashToken(token);

            // 把 hash 扩展到 64 位，每一位决定投 +1 还是 -1
            for (int i = 0; i < SIMHASH_BITS; i++) {
                // 取 hash 的第 i 位（通过右移 i 位后取最低位）
                int bit = (hash >> i) & 1;
                // bit = 1 → 投 +1 票，bit = 0 → 投 -1 票
                weights[i] += (bit == 1) ? 1 : -1;
            }
        }

        // 第四步：降维 - 每个位置 > 0 记为 1，否则记为 0
        long fingerprint = 0L;
        for (int i = 0; i < SIMHASH_BITS; i++) {
            if (weights[i] > 0) {
                fingerprint |= (1L << i);
            }
        }

        return fingerprint;
    }

    /**
     * 计算两个 SimHash 指纹的汉明距离（不同位的数量）
     *
     * 原理：两个 long 异或（XOR）后，1 的个数就是不同的位数
     * 类比：就像比较两个二进制数，有几位不一样
     *
     * @param hash1 指纹1
     * @param hash2 指纹2
     * @return 汉明距离（0 = 完全相同，64 = 完全不同）
     */
    public int hammingDistance(long hash1, long hash2) {
        // XOR：相同的位变 0，不同的位变 1
        long xor = hash1 ^ hash2;
        // 统计 1 的个数（Java 内置方法）
        return Long.bitCount(xor);
    }

    /**
     * 判断两个 SimHash 指纹是否足够相似
     *
     * @param hash1 指纹1
     * @param hash2 指纹2
     * @return true 如果汉明距离 <= 阈值
     */
    public boolean isSimilar(long hash1, long hash2) {
        int distance = hammingDistance(hash1, hash2);
        log.debug("SimHash hamming distance: {} (threshold: {})", distance, HAMMING_DISTANCE_THRESHOLD);
        return distance <= HAMMING_DISTANCE_THRESHOLD;
    }

    /**
     * 将 SimHash 转换为十六进制字符串（用于日志和存储）
     */
    public String simHashToHex(long hash) {
        return String.format("%016x", hash);
    }

    // ==================== MD5 精确指纹 ====================

    /**
     * 计算需求文本的 MD5 指纹（精确匹配，用于缓存 key）
     *
     * MD5 的特点：任何微小改动都会导致完全不同的哈希值
     * 适用场景：需要精确匹配的时候（作为缓存文件名）
     */
    public String fingerprint(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 algorithm not available", e);
        }
    }

    // ==================== 文本相似度 ====================

    /**
     * 计算两段文本的相似度（基于 SimHash 汉明距离）
     *
     * @param text1 文本1
     * @param text2 文本2
     * @return 相似度 0.0 ~ 1.0
     */
    public double similarity(String text1, String text2) {
        if (text1 == null || text2 == null) return 0.0;
        if (text1.equals(text2)) return 1.0;

        long hash1 = simHash(text1);
        long hash2 = simHash(text2);
        int distance = hammingDistance(hash1, hash2);

        // 归一化：距离 0 → 相似度 1.0，距离 64 → 相似度 0.0
        return 1.0 - (double) distance / SIMHASH_BITS;
    }

    // ==================== 模块 Diff ====================

    /**
     * 比较两个 ParsedRequirement 的模块差异
     */
    public ModuleDiff diffModules(ParsedRequirement oldReq, ParsedRequirement newReq) {
        ModuleDiff diff = new ModuleDiff();

        if (oldReq == null || oldReq.getModules() == null) {
            diff.setAllNew(true);
            if (newReq != null && newReq.getModules() != null) {
                for (var module : newReq.getModules()) {
                    diff.getAddedModules().add(module.getName());
                }
            }
            return diff;
        }

        Set<String> oldModuleNames = new HashSet<>();
        Set<String> newModuleNames = new HashSet<>();

        for (var module : oldReq.getModules()) {
            oldModuleNames.add(module.getName());
        }
        for (var module : newReq.getModules()) {
            newModuleNames.add(module.getName());
        }

        // 新增的模块
        for (String name : newModuleNames) {
            if (!oldModuleNames.contains(name)) {
                diff.getAddedModules().add(name);
            }
        }

        // 删除的模块
        for (String name : oldModuleNames) {
            if (!newModuleNames.contains(name)) {
                diff.getRemovedModules().add(name);
            }
        }

        // 修改的模块（名称相同但功能点不同）
        Set<String> commonModules = new HashSet<>(newModuleNames);
        commonModules.retainAll(oldModuleNames);

        for (String name : commonModules) {
            String oldFeatures = getModuleFeatures(oldReq, name);
            String newFeatures = getModuleFeatures(newReq, name);
            double sim = similarity(oldFeatures, newFeatures);
            if (sim < SIMILARITY_THRESHOLD) {
                diff.getModifiedModules().add(name);
            }
        }

        // 未变化的模块
        for (String name : commonModules) {
            if (!diff.getModifiedModules().contains(name)) {
                diff.getUnchangedModules().add(name);
            }
        }

        diff.setAllNew(diff.getAddedModules().size() == newModuleNames.size());
        diff.setHasChanges(!diff.getAddedModules().isEmpty()
                || !diff.getRemovedModules().isEmpty()
                || !diff.getModifiedModules().isEmpty());

        log.info("Module diff: added={}, removed={}, modified={}, unchanged={}",
                diff.getAddedModules().size(),
                diff.getRemovedModules().size(),
                diff.getModifiedModules().size(),
                diff.getUnchangedModules().size());

        return diff;
    }

    // ==================== 内部方法 ====================

    /**
     * 简单分词：提取中文词组（2字以上）和英文单词
     *
     * 示例："在线教育平台的课程管理功能" → ["在线", "教育", "平台", "课程", "管理", "功能"]
     */
    private List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        Matcher matcher = TOKEN_PATTERN.matcher(text);
        while (matcher.find()) {
            tokens.add(matcher.group());
        }
        return tokens;
    }

    /**
     * 对单个词计算 hash 值
     *
     * 使用 Java 内置的 String.hashCode()，简单高效
     * 对于 SimHash 来说，hash 不需要加密安全，只需要分布均匀
     */
    private int hashToken(String token) {
        // 使用 FNV-1a 风格的简单 hash，比 String.hashCode() 分布更均匀
        int hash = 0x811c9dc5; // FNV offset basis
        for (int i = 0; i < token.length(); i++) {
            hash ^= token.charAt(i);
            hash *= 0x01000193; // FNV prime
        }
        return hash;
    }

    private String getModuleFeatures(ParsedRequirement req, String moduleName) {
        for (var module : req.getModules()) {
            if (moduleName.equals(module.getName())) {
                return String.join(",", module.getFeatures());
            }
        }
        return "";
    }

    // ==================== 数据类 ====================

    /**
     * 模块差异结果
     */
    @Data
    public static class ModuleDiff {
        /** 新增的模块 */
        private Set<String> addedModules = new HashSet<>();
        /** 删除的模块 */
        private Set<String> removedModules = new HashSet<>();
        /** 修改的模块（功能点变化） */
        private Set<String> modifiedModules = new HashSet<>();
        /** 未变化的模块 */
        private Set<String> unchangedModules = new HashSet<>();
        /** 是否全部是新增的 */
        private boolean allNew = false;
        /** 是否有任何变化 */
        private boolean hasChanges = false;
    }
}
