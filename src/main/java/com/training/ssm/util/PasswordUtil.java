package com.training.ssm.util;

import java.io.UnsupportedEncodingException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

/**
 * 口令摘要工具：SHA-256 加盐。
 *
 * <p>规则：数据库保存的摘要 = SHA-256(salt + 明文口令) 的十六进制小写串；
 * salt 是 16 字节随机数的十六进制表示，与摘要分两列存放。</p>
 *
 * <p>为什么必须加盐：同样的口令在不同用户下摘要不同，攻击者无法用一张彩虹表
 * 一次性还原全库口令；盐本身不需要保密，它的作用是消除「相同口令 = 相同摘要」这一特征。</p>
 */
public final class PasswordUtil {

    /** 摘要算法 */
    private static final String ALGORITHM = "SHA-256";
    /** 盐长度：32 个十六进制字符 = 16 字节随机数 */
    private static final int SALT_HEX_LENGTH = 32;
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private PasswordUtil() {
        // 工具类不允许实例化
    }

    /**
     * 生成随机盐。
     *
     * @return 32 位小写十六进制字符串
     */
    public static String randomSalt() {
        byte[] bytes = new byte[SALT_HEX_LENGTH / 2];
        new SecureRandom().nextBytes(bytes);
        return toHex(bytes);
    }

    /**
     * 计算加盐摘要。
     *
     * @param rawPassword 明文口令
     * @param salt        该用户的盐
     * @return 64 位小写十六进制摘要
     */
    public static String encrypt(String rawPassword, String salt) {
        if (rawPassword == null || salt == null) {
            throw new IllegalArgumentException("口令与盐均不能为空");
        }
        return sha256(salt + rawPassword);
    }

    /**
     * 校验口令。使用常量时间比较，避免通过响应时间差异逐位猜测摘要。
     *
     * @param rawPassword  用户本次输入的明文
     * @param salt         库中该用户的盐
     * @param storedDigest 库中保存的摘要
     * @return 是否匹配
     */
    public static boolean matches(String rawPassword, String salt, String storedDigest) {
        if (rawPassword == null || salt == null || storedDigest == null) {
            return false;
        }
        String actual = encrypt(rawPassword, salt);
        return constantTimeEquals(actual, storedDigest);
    }

    /**
     * 纯 SHA-256（用于兼容既有测试数据 / 工具调用）。
     */
    public static String sha256(String text) {
        try {
            MessageDigest digest = MessageDigest.getInstance(ALGORITHM);
            return toHex(digest.digest(text.getBytes("UTF-8")));
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 是 JDK 必备算法，正常环境不会走到这里
            throw new IllegalStateException("当前 JDK 不支持 SHA-256", e);
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException("当前 JDK 不支持 UTF-8", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(HEX[(b >> 4) & 0x0F]).append(HEX[b & 0x0F]);
        }
        return sb.toString();
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a.length() != b.length()) {
            return false;
        }
        int result = 0;
        for (int i = 0; i < a.length(); i++) {
            result |= a.charAt(i) ^ b.charAt(i);
        }
        return result == 0;
    }
}
