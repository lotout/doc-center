package com.training.ssm.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * 口令摘要工具单元测试。
 *
 * <p>重点验证两件事：</p>
 * <ol>
 *   <li>data.sql 中预置的测试账号摘要与代码算法一致（否则登录永远失败，这是最常见的整合问题）；</li>
 *   <li>同一口令配不同盐得到不同摘要，证明加盐确实生效。</li>
 * </ol>
 */
public class PasswordUtilTest {

    /** 与 sql/data.sql 中 zhangsan 的记录保持一致 */
    private static final String ZHANGSAN_SALT = "3f9a1c7d2b8e405a61d3f7c9b0e2458a";
    private static final String ZHANGSAN_DIGEST =
            "edb7eff8593ec36ba17567e87c5fd40b8c4eeaf9a586a45d03c991cd4f4e77d0";

    /** 与 sql/data.sql 中 lisi 的记录保持一致 */
    private static final String LISI_SALT = "8c2e5a91d47b306f5e8a1c3d9b7f0246";

    @Test
    public void testMatchesPreparedData() {
        assertTrue("预置账号摘要必须能被校验通过",
                PasswordUtil.matches("123456", ZHANGSAN_SALT, ZHANGSAN_DIGEST));
    }

    @Test
    public void testRejectWrongPassword() {
        assertFalse(PasswordUtil.matches("1234567", ZHANGSAN_SALT, ZHANGSAN_DIGEST));
        assertFalse(PasswordUtil.matches("123456", LISI_SALT, ZHANGSAN_DIGEST));
    }

    @Test
    public void testSamePasswordDifferentSaltGivesDifferentDigest() {
        String a = PasswordUtil.encrypt("123456", ZHANGSAN_SALT);
        String b = PasswordUtil.encrypt("123456", LISI_SALT);
        assertNotEquals("不同盐必须产生不同摘要，否则加盐没有意义", a, b);
        assertEquals("摘要长度固定 64 位十六进制", 64, a.length());
    }

    @Test
    public void testRandomSalt() {
        String salt = PasswordUtil.randomSalt();
        assertEquals(32, salt.length());
        assertNotEquals(salt, PasswordUtil.randomSalt());
    }
}
