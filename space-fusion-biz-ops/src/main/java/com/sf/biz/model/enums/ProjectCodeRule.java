package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDate;

/**
 * 项目类型与项目代号生成规则
 * <p>
 * 前端通过「项目类型」的标识（{@link #getCode()}）选择生成规则，共 5 套规则，
 * 全部规则集中在本文件内维护。
 * </p>
 * <p>
 * 编号格式：前缀 + 2 位年份号 + 3 位顺序号，中间不含「+」与「[]」。
 * </p>
 * <table border="1">
 *   <tr><th>项目类型</th><th>规则</th><th>示例</th></tr>
 *   <tr><td>型号</td><td>XH + 年份号 + 顺序号</td><td>2021 年第 15 个型号项目 → XH21015</td></tr>
 *   <tr><td>单机产品销售</td><td>CP + 年份号 + 顺序号</td><td>2021 年第 192 个 → CP21192</td></tr>
 *   <tr><td>协外</td><td>XW + 年份号 + 顺序号</td><td>2020 年第 6 个 → XW20006</td></tr>
 *   <tr><td>预先研究</td><td>YY + 年份号 + 顺序号</td><td>2021 年第 12 个 → YY21012</td></tr>
 *   <tr><td>自主研发</td><td>ZY + 年份号 + 顺序号</td><td>2021 年第 1 个 → ZY21001</td></tr>
 * </table>
 * <ul>
 *   <li>年份号取项目创建时所属自然年份的后 2 位；</li>
 *   <li>顺序号以自然年为周期，从 001 起始，按同一分类依次编排；</li>
 *   <li>项目代号一经生成不可修改，转立项（开拓 → 立项）时不重算。</li>
 * </ul>
 *
 * @author Wh
 * @since 2026-12-17
 */
@Getter
@AllArgsConstructor
public enum ProjectCodeRule {

    /**
     * 型号
     */
    MODEL(1, "型号", "XH"),

    /**
     * 单机产品销售
     */
    SINGLE_PRODUCT(2, "单机产品销售", "CP"),

    /**
     * 协外
     */
    EXTERNAL(3, "协外", "XW"),

    /**
     * 预先研究
     */
    PRE_RESEARCH(4, "预先研究", "YY"),

    /**
     * 自主研发
     */
    INDEPENDENT_RD(5, "自主研发", "ZY");

    /**
     * 数据库存储值 / 前端传入的标识
     */
    @JsonValue
    @EnumValue
    private final Integer code;

    /**
     * 项目类型中文名
     */
    private final String label;

    /**
     * 编号前缀
     */
    private final String prefix;

    /**
     * 按规则拼装项目代号
     *
     * @param year      年份，取后 2 位
     * @param sequence  顺序号，从 1 起始
     * @return 项目代号，如 XH21015
     */
    public String build(int year, int sequence) {
        return prefix + String.format("%02d", Math.floorMod(year, 100))
                + String.format("%03d", sequence);
    }

    /**
     * 解析前端传入的标识
     *
     * @param code 标识
     * @return 规则，未匹配返回 null
     */
    public static ProjectCodeRule of(Integer code) {
        if (code == null) {
            return null;
        }
        for (ProjectCodeRule rule : values()) {
            if (rule.code.equals(code)) {
                return rule;
            }
        }
        return null;
    }

    /**
     * 解析前端传入值：支持标识（数字）、项目类型中文名、编号前缀
     *
     * @param value 标识或中文名
     * @return 规则，未匹配返回 null
     */
    @JsonCreator
    public static ProjectCodeRule fromValue(String value) {
        if (value == null) {
            return null;
        }
        String text = value.trim();
        // 优先按标识解析
        try {
            ProjectCodeRule rule = of(Integer.valueOf(text));
            if (rule != null) {
                return rule;
            }
        } catch (NumberFormatException ignored) {
            // 非数字，继续按中文名/前缀解析
        }
        for (ProjectCodeRule rule : values()) {
            if (rule.label.equals(text) || rule.prefix.equalsIgnoreCase(text)) {
                return rule;
            }
        }
        return null;
    }

    /**
     * 取当年归属年份（2 位）
     *
     * @param date 日期
     * @return 2 位年份号
     */
    public static int yearOf(LocalDate date) {
        return date == null ? LocalDate.now().getYear() : date.getYear();
    }
}
