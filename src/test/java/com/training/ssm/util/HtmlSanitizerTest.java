package com.training.ssm.util;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 富文本白名单的单测：这几条是验收里会直接演示的攻击载荷。
 */
public class HtmlSanitizerTest {

    @Test
    public void scriptTagIsRemovedWithItsBody() {
        String input = "<h2>标题</h2><script>alert(1)</script><p>正文</p>";
        String out = HtmlSanitizer.clean(input);
        assertFalse(out.toLowerCase().contains("script"));
        assertFalse(out.contains("alert(1)"));
        assertTrue(out.contains("<h2>标题</h2>"));
        assertTrue(out.contains("<p>正文</p>"));
    }

    @Test
    public void eventHandlerAttributesAreRemoved() {
        String out = HtmlSanitizer.clean("<img src=x onerror=alert(4)><p onclick=\"alert(2)\">正文</p>");
        assertFalse(out.toLowerCase().contains("onerror"));
        assertFalse(out.toLowerCase().contains("onclick"));
        assertTrue(out.contains("正文"));
    }

    @Test
    public void javascriptUrlIsReplacedWhole() {
        String out = HtmlSanitizer.clean("<a href=\"javascript:alert(3)\">链接</a>");
        assertFalse(out.toLowerCase().contains("javascript:"));
        // 不能只替换协议前缀而留下 alert(3)"> 这种残片
        assertFalse(out.contains("alert(3)"));
        assertTrue(out.contains("href=\"#\""));
        assertTrue(out.contains("链接"));
    }

    @Test
    public void normalRichTextIsKept() {
        String out = HtmlSanitizer.clean("<p>正文</p><ul><li>一</li></ul><img src=\"/media/12\">");
        assertEquals("<p>正文</p><ul><li>一</li></ul><img src=\"/media/12\">", out);
    }

    @Test
    public void nullAndEmptyAreSafe() {
        assertEquals(null, HtmlSanitizer.clean(null));
        assertEquals("", HtmlSanitizer.clean(""));
    }
}
