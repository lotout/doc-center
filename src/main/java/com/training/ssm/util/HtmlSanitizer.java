package com.training.ssm.util;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 富文本白名单过滤（写库前执行，展示端不再二次处理）。
 *
 * <p>为什么在写库前清洗：同一篇正文会出现在后台预览、前台详情、搜索摘要等多个出口，
 * 若在每个出口各过滤一次，漏一处就是一处 XSS；入库前清洗只有一处，出口可以放心用
 * {@code <c:out escapeXml="false"/>} 直接渲染。</p>
 *
 * <p>三层处理：整段删除危险容器标签（script/style/iframe/object/embed…）→ 去掉所有
 * {@code on*} 事件属性 → 把 {@code javascript:} 之类的伪协议链接整体替换为 {@code #}。</p>
 *
 * <p>伪协议必须整段替换而不是只替换协议前缀：只把 {@code href="javascript:} 换成
 * {@code href="#} 会留下 {@code alert(1)">} 这样的残片，虽然不执行，但会破坏后续 HTML 结构。</p>
 */
public final class HtmlSanitizer {

    /** 危险容器：连同内容一起删除，只删标签会留下可执行的脚本正文 */
    private static final Pattern SCRIPT = Pattern.compile(
            "(?is)<\\s*(script|style|iframe|object|embed|link|meta|form)[^>]*>.*?<\\s*/\\s*\\1\\s*>");

    /** 未闭合的危险标签（例如只写了一半的 <script src=...>） */
    private static final Pattern DANGLING = Pattern.compile(
            "(?is)<\\s*/?\\s*(script|style|iframe|object|embed|link|meta)[^>]*>");

    /** 事件属性：onclick / onerror / onload … */
    private static final Pattern EVENT = Pattern.compile(
            "(?i)\\son\\w+\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)");

    /** href / src 的完整取值，用于判断伪协议 */
    private static final Pattern URL_ATTR = Pattern.compile(
            "(?i)(href|src)\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]*)");

    private HtmlSanitizer() {
    }

    public static String clean(String html) {
        if (html == null || html.length() == 0) {
            return html;
        }
        String s = SCRIPT.matcher(html).replaceAll("");
        s = DANGLING.matcher(s).replaceAll("");
        s = EVENT.matcher(s).replaceAll("");
        return neutralizeBadUrls(s);
    }

    private static String neutralizeBadUrls(String html) {
        Matcher matcher = URL_ATTR.matcher(html);
        StringBuffer out = new StringBuffer(html.length());
        while (matcher.find()) {
            String attr = matcher.group(1);
            String value = matcher.group(2) == null ? "" : matcher.group(2);
            String bare = value.replace("\"", "").replace("'", "")
                    .replaceAll("\\s+", "").toLowerCase();
            if (bare.startsWith("javascript:") || bare.startsWith("vbscript:")
                    || bare.startsWith("data:text/html")) {
                matcher.appendReplacement(out,
                        Matcher.quoteReplacement(attr + "=\"#\""));
            } else {
                matcher.appendReplacement(out, Matcher.quoteReplacement(matcher.group()));
            }
        }
        matcher.appendTail(out);
        return out.toString();
    }

    /**
     * 纯文本字段（标题、摘要）的去标签处理：这些字段在 JSP 里用 {@code <c:out>} 输出，
     * 不需要保留任何 HTML，这里顺手把标签压平，避免列表页显示成一堆尖括号。
     */
    public static String stripTags(String text) {
        if (text == null || text.length() == 0) {
            return text;
        }
        return DANGLING.matcher(SCRIPT.matcher(text).replaceAll("")).replaceAll("").trim();
    }
}
