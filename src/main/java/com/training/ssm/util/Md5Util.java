package com.training.ssm.util;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 流式 MD5 计算工具（课后拓展：同一文件重复上传去重）。
 *
 * <p>为什么用流而不是先落盘再读：上传文件最大 10MB，但这里按流处理可以避免
 * 在内存里整份载入，也避免「先写盘再发现重复」的垃圾文件。</p>
 */
public final class Md5Util {

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private Md5Util() {
    }

    /**
     * 计算输入流的 MD5，调用方负责关闭流。
     *
     * @param in 输入流
     * @return 32 位小写十六进制摘要
     */
    public static String md5(InputStream in) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            byte[] result = digest.digest();
            StringBuilder sb = new StringBuilder(result.length * 2);
            for (byte b : result) {
                sb.append(HEX[(b >> 4) & 0x0F]).append(HEX[b & 0x0F]);
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("当前 JDK 不支持 MD5", e);
        }
    }
}
