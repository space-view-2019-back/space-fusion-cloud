package com.sf.biz.util;

import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 预算名称归一化工具
 * <p>
 * Excel 里的名称是脏的：全角短横线、空格、年份前缀（2026年）、项目名前缀（2026年 QX-1 材料费）、
 * 同名不同写法（发运运杂 / 发运运杂费）。匹配模板前统一在这里做归一化。
 * </p>
 *
 * @author Wh
 * @since 2026-11-18
 */
public final class BudgetNameUtil {

    /**
     * 年份前缀：2026年 / 2026 年 / 2026年度 / 26年
     */
    private static final Pattern YEAR_PREFIX = Pattern.compile("^(20\\d{2}|\\d{2})\\s*年(度)?");

    /**
     * 科目名末尾可去掉的“费”后缀，用于宽松匹配
     */
    private static final List<String> FEE_SUFFIX = Arrays.asList("费用", "费");

    /**
     * 项目编号前缀：YY21001- / XH22002- / ZY23002- 等（2~4 位字母 + 4~8 位数字 + 短横线）
     */
    private static final Pattern PROJECT_CODE_PREFIX = Pattern.compile("^[a-z]{1,4}\\d{4,8}-");

    private BudgetNameUtil() {
    }

    private static final Pattern SPACE = Pattern.compile("\\s+");

    /**
     * 归一化：全角转半角 → 去所有空白 → 短横线统一 → 小写
     *
     * @param name 原始名称
     * @return 归一化名称，null 安全
     */
    public static String normalize(String name) {
        if (StrUtil.isBlank(name)) {
            return StrUtil.EMPTY;
        }
        String text = Convert.toDBC(name).trim();
        text = SPACE.matcher(text).replaceAll(StrUtil.EMPTY);
        text = text.replace('－', '-')
                .replace('—', '-')
                .replace('–', '-')
                .replace('_', '-');
        return text.toLowerCase();
    }

    /**
     * 去掉年份前缀并归一化
     *
     * @param name 原始名称
     * @return 去掉年份前缀后的归一化名称
     */
    public static String normalizeWithoutYear(String name) {
        String text = StrUtil.blankToDefault(name, StrUtil.EMPTY).trim();
        text = Convert.toDBC(text);
        text = YEAR_PREFIX.matcher(text).replaceFirst(StrUtil.EMPTY);
        return normalize(text);
    }

    /**
     * 去掉末尾的“费/费用”，用于宽松匹配（发运运杂费 ≈ 发运运杂）
     *
     * @param normalizedName 已归一化名称
     * @return 去后缀名称
     */
    public static String removeFeeSuffix(String normalizedName) {
        String text = StrUtil.blankToDefault(normalizedName, StrUtil.EMPTY);
        for (String suffix : FEE_SUFFIX) {
            if (text.length() > suffix.length() && text.endsWith(suffix)) {
                return text.substring(0, text.length() - suffix.length());
            }
        }
        return text;
    }

    /**
     * 取名称最后一段（空格分隔），Excel 的科目名均为「项目名 + 空格 + 科目（-明细）」
     *
     * @param name 原始名称
     * @return 最后一段
     */
    public static String lastSegment(String name) {
        if (StrUtil.isBlank(name)) {
            return StrUtil.EMPTY;
        }
        String text = Convert.toDBC(name).trim();
        text = SPACE.matcher(text).replaceAll(" ").trim();
        int idx = text.lastIndexOf(' ');
        String segment = idx >= 0 ? text.substring(idx + 1) : text;
        return segment.trim();
    }

    /**
     * 去掉项目编号前缀：XH22002-DJCP-2 → DJCP-2，YY21001-JKW → JKW
     * <p>Excel 里常带财务项目编号前缀，系统项目名通常只有后半段，匹配时两边都要试。</p>
     *
     * @param normalizedName 已归一化名称（小写、无空格）
     * @return 去掉前缀后的名称；不匹配前缀时原样返回
     */
    public static String stripProjectCodePrefix(String normalizedName) {
        if (StrUtil.isBlank(normalizedName)) {
            return normalizedName;
        }
        return PROJECT_CODE_PREFIX.matcher(normalizedName).replaceFirst("");
    }

    /**
     * 是否汇总层节点：预研项目 / 型号项目 / 2026年预研项目 / 2026年型号项目
     *
     * @param name 原始名称
     * @return true=汇总层，需要继续下钻
     */
    public static boolean isAggregatorName(String name) {
        String normalized = normalizeWithoutYear(name);
        return normalized.endsWith("预研项目") || normalized.endsWith("型号项目");
    }

    /**
     * 拆分「一级科目-明细」，按第一个短横线切
     *
     * @param segment 科目段，如「材料费-星敏感器」
     * @return [科目, 明细]，无明细时第二项为 null
     */
    public static String[] splitSubjectDetail(String segment) {
        String text = StrUtil.blankToDefault(segment, StrUtil.EMPTY).trim();
        int idx = text.indexOf('-');
        if (idx <= 0) {
            return new String[]{text, null};
        }
        String subject = text.substring(0, idx).trim();
        String detail = text.substring(idx + 1).trim();
        return new String[]{subject, StrUtil.isBlank(detail) ? null : detail};
    }

}
