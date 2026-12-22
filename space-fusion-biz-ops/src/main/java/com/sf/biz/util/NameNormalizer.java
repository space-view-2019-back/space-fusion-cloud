package com.sf.biz.util;

import java.text.Normalizer;
import java.util.regex.Pattern;

/**
 * 名称归一化工具
 * <p>用于中文名称（部门名、人员姓名）与主数据的匹配：
 * Excel 单元格常带有全角空格、换行、零宽字符，从网页/钉钉复制的中文还会夹杂半角空格，
 * 直接用原始值匹配主数据必然失配。这里统一做「NFKC 归一化 + 去除所有空白与不可见字符」，
 * 使「张 三」「张三\n」「　张三」与主数据中的「张三」等价。</p>
 *
 * @author Wh
 * @since 2026-12-18
 */
public final class NameNormalizer {

    /**
     * 空白与不可见字符：半角空白、全角空格、不换行空格、零宽字符、BOM
     */
    private static final Pattern BLANK_PATTERN =
            Pattern.compile("[\\s\\u00A0\\u200B\\u200C\\u200D\\uFEFF]+");

    private NameNormalizer() {
    }

    /**
     * 归一化名称
     *
     * @param text 原始文本
     * @return 归一化结果；入参为 null 时返回 null
     */
    public static String normalize(String text) {
        if (text == null) {
            return null;
        }
        String value = Normalizer.normalize(text, Normalizer.Form.NFKC);
        return BLANK_PATTERN.matcher(value).replaceAll("");
    }

    /**
     * 归一化后是否为空
     *
     * @param text 原始文本
     * @return true 表示归一化后无有效字符
     */
    public static boolean isBlank(String text) {
        String value = normalize(text);
        return value == null || value.isEmpty();
    }

}
