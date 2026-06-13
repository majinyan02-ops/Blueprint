package com.vibecoding.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FilenameUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@Slf4j
public class FileUtil {

    private FileUtil() {
    }

    /**
     * 读取文件内容为字符串
     */
    public static String readFileToString(String filePath) throws IOException {
        return Files.readString(Paths.get(filePath), StandardCharsets.UTF_8);
    }

    /**
     * 读取文件内容为字符串
     */
    public static String readFileToString(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    /**
     * 读取文件的所有行
     */
    public static List<String> readLines(String filePath) throws IOException {
        return Files.readAllLines(Paths.get(filePath), StandardCharsets.UTF_8);
    }

    /**
     * 将字符串写入文件
     */
    public static void writeStringToFile(String filePath, String content) throws IOException {
        Path path = Paths.get(filePath);
        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        Files.writeString(path, content, StandardCharsets.UTF_8);
    }

    /**
     * 获取文件扩展名
     */
    public static String getExtension(String fileName) {
        return FilenameUtils.getExtension(fileName);
    }

    /**
     * 获取不含扩展名的文件名
     */
    public static String getBaseName(String fileName) {
        return FilenameUtils.getBaseName(fileName);
    }

    /**
     * 判断文件扩展名是否在允许的列表中
     */
    public static boolean isAllowedExtension(String fileName, List<String> allowedExtensions) {
        String ext = getExtension(fileName).toLowerCase();
        return allowedExtensions.contains(ext);
    }

    /**
     * 读取上传文件的文本内容（根据文件类型自动处理编码）
     */
    public static String readUploadedFileContent(byte[] content, String originalFilename) {
        String extension = getExtension(originalFilename).toLowerCase();
        // 对于文本类文件，使用 UTF-8 编码读取
        List<String> textExtensions = List.of("txt", "md", "json", "xml", "yml", "yaml",
                "java", "js", "ts", "py", "html", "css", "sql", "properties", "csv");
        if (textExtensions.contains(extension)) {
            return new String(content, StandardCharsets.UTF_8);
        }
        // 对于二进制文件，返回 Base64 编码
        return java.util.Base64.getEncoder().encodeToString(content);
    }
}
