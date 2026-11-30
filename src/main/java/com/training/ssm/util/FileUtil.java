package com.training.ssm.util;

import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * 文件相关工具：扩展名解析、类型白名单判断、UUID 重命名、日期目录、分类目录。
 *
 * <p>这些方法都是纯函数，与 Spring 容器无关，便于单元测试。</p>
 */
public final class FileUtil {

    /** 扩展名分组：用于「按类型分类存放」，让磁盘目录本身也能反映业务含义 */
    private static final List<String> DOC_EXT = Arrays.asList("pdf", "doc", "docx");
    private static final List<String> IMAGE_EXT = Arrays.asList("jpg", "png");
    private static final List<String> ARCHIVE_EXT = Arrays.asList("zip");

    private FileUtil() {
    }

    /**
     * 取扩展名（小写、不含点）。没有扩展名返回空串。
     */
    public static String getExtension(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot + 1).toLowerCase();
    }

    /**
     * 扩展名是否在白名单内。
     *
     * @param ext         小写扩展名
     * @param allowedCsv  形如 "pdf,jpg,png,doc,docx,zip" 的配置串
     */
    public static boolean isAllowedExtension(String ext, String allowedCsv) {
        if (ext == null || ext.length() == 0 || allowedCsv == null) {
            return false;
        }
        for (String item : allowedCsv.split(",")) {
            if (item.trim().equalsIgnoreCase(ext)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 按扩展名归类，返回分类目录名：document / image / archive / other。
     * 对应需求「进行文件的分类」。
     */
    public static String getCategory(String ext) {
        if (ext == null) {
            return "other";
        }
        if (DOC_EXT.contains(ext)) {
            return "document";
        }
        if (IMAGE_EXT.contains(ext)) {
            return "image";
        }
        if (ARCHIVE_EXT.contains(ext)) {
            return "archive";
        }
        return "other";
    }

    /**
     * 生成落盘文件名：UUID + 原扩展名。
     * 用 UUID 而不是用户原始名，从根上消除路径穿越（../）与同名覆盖两个风险。
     */
    public static String buildStoreName(String ext) {
        String uuid = java.util.UUID.randomUUID().toString().replace("-", "");
        return ext == null || ext.length() == 0 ? uuid : uuid + "." + ext;
    }

    /**
     * 生成日期目录，例如 2026/11。
     *
     * @param date   当前时间
     * @param pattern yyyy/MM
     */
    public static String buildDatePath(Date date, String pattern) {
        String p = (pattern == null || pattern.trim().length() == 0) ? "yyyy/MM" : pattern;
        return new SimpleDateFormat(p).format(date == null ? new Date() : date);
    }

    /**
     * 清洗用于日志与展示的文件名：去掉控制字符，避免响应头注入（CR/LF 注入）。
     */
    public static String sanitizeForHeader(String name) {
        if (name == null) {
            return "download";
        }
        String cleaned = name.replaceAll("[\\r\\n\\t]", "_").trim();
        return cleaned.length() == 0 ? "download" : cleaned;
    }
}
