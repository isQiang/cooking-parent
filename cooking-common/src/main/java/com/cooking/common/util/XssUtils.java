package com.cooking.common.util;

import java.util.regex.Pattern;

/**
 * XSS 校验与转义工具：
 * <ul>
 *   <li>{@link #containsXss(String)}：检测输入中是否包含常见 XSS 载荷（危险标签 / 事件属性 / 危险协议 / CSS expression），用于入参校验；</li>
 *   <li>{@link #escapeHtml(String)}：把 HTML 特殊字符转成实体，用于输出侧兜底；</li>
 *   <li>{@link #stripHtml(String)}：移除 HTML 标签，用于只允许纯文本的场景。</li>
 * </ul>
 * 校验基于特征正则，不能覆盖所有绕过手法；输出侧仍应做好转义 / 纯文本渲染。
 */
public final class XssUtils {
    private XssUtils() {
    }

    /** 可执行脚本或可嵌入外部内容的危险 HTML 标签 */
    private static final Pattern DANGEROUS_TAG = Pattern.compile(
            "(?i)<\\s*/?\\s*(script|iframe|frame|frameset|object|embed|applet|meta|link|style|form|input|button|textarea|select|svg|math|img|video|audio|source|details|marquee|base|body|html)(?=[\\s/>]|$)");
    /** 标签事件属性，如 onerror= / onload= / onclick= */
    private static final Pattern EVENT_ATTRIBUTE = Pattern.compile(
            "(?i)\\bon(abort|blur|change|click|contextmenu|copy|cut|dblclick|drag|drop|error|focus|input|keydown|keypress|keyup|load|mousedown|mousemove|mouseout|mouseover|mouseup|paste|pointerover|reset|resize|scroll|select|submit|toggle|touchstart|touchend|unload|wheel)\\s*=");
    /** 危险协议：javascript: / vbscript: / data:text/html（允许协议字母间夹杂空白或控制字符） */
    private static final Pattern DANGEROUS_PROTOCOL = Pattern.compile(
            "(?i)j\\s*a\\s*v\\s*a\\s*s\\s*c\\s*r\\s*i\\s*p\\s*t\\s*:|v\\s*b\\s*s\\s*c\\s*r\\s*i\\s*p\\s*t\\s*:|data\\s*:\\s*text/html");
    /** CSS expression() 注入 */
    private static final Pattern CSS_EXPRESSION = Pattern.compile("(?i)expression\\s*\\(");
    /** 任意 HTML 标签（stripHtml 使用） */
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]*>");

    /**
     * 判断文本是否包含 XSS 攻击特征。
     * null 或空白字符串视为安全。
     *
     * @param value 待校验文本
     * @return true 表示存在 XSS 风险
     */
    public static boolean containsXss(String value) {
        if (value == null || value.isBlank()) return false;
        return DANGEROUS_TAG.matcher(value).find()
                || EVENT_ATTRIBUTE.matcher(value).find()
                || DANGEROUS_PROTOCOL.matcher(value).find()
                || CSS_EXPRESSION.matcher(value).find();
    }

    /**
     * 判断文本是否安全（不包含 XSS 攻击特征）。
     *
     * @param value 待校验文本
     * @return true 表示安全；null / 空白视为安全
     */
    public static boolean isSafe(String value) {
        return !containsXss(value);
    }

    /**
     * HTML 转义：把 &amp; &lt; &gt; &quot; &#39; 转成 HTML 实体，防止文本被当作标签或脚本执行。
     * null 原样返回。
     *
     * @param value 原始文本
     * @return 转义后的文本
     */
    public static String escapeHtml(String value) {
        if (value == null) return null;
        StringBuilder sb = new StringBuilder(value.length() + 16);
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * 移除文本中的 HTML 标签（如 &lt;script&gt;alert(1)&lt;/script&gt; → alert(1)）。
     * null 或空白字符串返回空字符串。
     *
     * @param value 原始文本
     * @return 移除标签后的纯文本
     */
    public static String stripHtml(String value) {
        if (value == null || value.isBlank()) return "";
        return HTML_TAG.matcher(value).replaceAll("").trim();
    }
}
