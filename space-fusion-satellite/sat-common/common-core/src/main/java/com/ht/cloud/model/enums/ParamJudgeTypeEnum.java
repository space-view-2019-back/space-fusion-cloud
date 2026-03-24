package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import com.ht.cloud.model.vo.rule.RuleComponentVo;
import com.ht.cloud.model.vo.rule.RuleTypeVo;
import com.sf.core.utils.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

@Getter
@AllArgsConstructor
public enum ParamJudgeTypeEnum {

    GT("阈值类", "大于", "gt", Arrays.asList(RuleComponentVo.builder().component("input").label("大于").placeholder("请输入大于该数值").build()), "> %s"),
    GE("阈值类", "大于等于", "ge", Arrays.asList(RuleComponentVo.builder().component("input").label("大于等于").placeholder("请输入大于等于该数值").build()), ">= %s"),
    LT("阈值类", "小于", "lt", Arrays.asList(RuleComponentVo.builder().component("input").label("小于").placeholder("请输入小于该数值").build()), "< %s"),
    LE("阈值类", "小于等于", "le", Arrays.asList(RuleComponentVo.builder().component("input").label("小于等于").placeholder("请输入小于等于该数值").build()), "<= %s"),
    EQ("阈值类", "等于", "eq", Arrays.asList(RuleComponentVo.builder().component("input").label("等于").placeholder("请输入等于该数值").build()), "= %s"),
    NE("阈值类", "不等于", "ne", Arrays.asList(RuleComponentVo.builder().component("input").label("不等于").placeholder("请输入不等于该数值").build()), "!= %s"),
    BETWEEN("阈值类", "在范围内", "between", Arrays.asList(RuleComponentVo.builder().component("input").label("起始值").placeholder("请输入起始值").build(), RuleComponentVo.builder().component("input").label("结束值").placeholder("请输入结束值").build()), "在(%s ~ %s)内"),
    NOT_BETWEEN("阈值类", "不在范围内", "notBetween", Arrays.asList(RuleComponentVo.builder().component("input").label("起始值").placeholder("请输入起始值").build(), RuleComponentVo.builder().component("input").label("结束值").placeholder("请输入结束值").build()), "不在(%s)内"),

    IN("状态类", "在给定值中", "at", Arrays.asList(RuleComponentVo.builder().component("select").label("给定值").placeholder("请输入在该给定值中的数值").build()), "在列表 (%s)中"),
    NOT_IN("状态类", "不在给定值中", "notIn", Arrays.asList(RuleComponentVo.builder().component("select").label("不在给定值中").placeholder("请输入不在该给定值中的数值").build()), "不在列表 (%s)中"),
    INCR("趋势类", "递增", "incr", null, "递增"),
    DECR("趋势类", "递减", "decr", null, "递减"),
    REMAIN("趋势类", "不变", "remain", null, "不变"),
    //	UP("趋势类","上升趋势","up",null,"[上升趋势]"),
//	DOWN("趋势类","下降趋势","down",null,"[下降趋势]"),
    MODULAR_ADD("计数类", "模加", "modularAdd", Arrays.asList(RuleComponentVo.builder().component("input").label("最小值").placeholder("请输入最小值").build(), RuleComponentVo.builder().component("input").label("最大值").placeholder("请输入最大值").build()), "累加1在范围(%s)中"),
    RANGE_CHANGE("计数类", "范围变化", "rangeChange", Arrays.asList(RuleComponentVo.builder().component("switch").label("递增").placeholder("请输入是否递增").build(), RuleComponentVo.builder().component("input").label("最大变化值").placeholder("请输入最大变化值").build()), "%s"),
    //    NOT_UPDATE("变化类","不更新","notUpdate",Arrays.asList(RuleComponentVo.builder().component("input").label("持续时间").placeholder("请输入持续时间").build()),"持续[%s]秒[不更新]"),
    NOT_UPDATE("变化类", "不更新", "notUpdate", null, "不更新"),
    ;

    private String type;

    private String desc;

    @EnumValue
    @JsonValue
    private String code;

    private List<RuleComponentVo> components;

    private String msgFmt;


    public static ParamJudgeTypeEnum getEnum(String code) {
        ParamJudgeTypeEnum[] enums = ParamJudgeTypeEnum.values();
        for (ParamJudgeTypeEnum temp : enums) {
            if (temp.getCode().equals(code)) {
                return temp;
            }
        }
        return null;
    }

    public RuleTypeVo toVo() {
        return RuleTypeVo.builder()
                .type(getType())
                .desc(getDesc())
                .components(getComponents())
                .code(getCode()).build();
    }

    /**
     * 对 "阈值类" 的判断类型进行逻辑取反。
     * 如果当前枚举不是 "阈值类"，或者没有定义取反逻辑，则返回 Optional.empty()。
     *
     * @return 一个包含取反后枚举的 Optional，或者一个空的 Optional。
     */
    public ParamJudgeTypeEnum negate() {
        // 首先检查是否是 "阈值类"
        if (!"阈值类".equals(this.type)) {
            return null;
        }
        // 使用 switch 语句处理取反逻辑
        switch (this) {
            case GT:
                return LE; // 大于 (>) 的取反是 小于等于 (<=)
            case LE:
                return GT; // 小于等于 (<=) 的取反是 大于 (>)
            case LT:
                return GE; // 小于 (<) 的取反是 大于等于 (>=)
            case GE:
                return LT; // 大于等于 (>=) 的取反是 小于 (<)
            case EQ:
                return NE; // 等于 (=) 的取反是 不等于 (!=)
            case NE:
                return EQ; // 不等于 (!=) 的取反是 等于 (=)

            case BETWEEN:
                return NOT_BETWEEN; // 在范围内 的取反是 不在范围内
            case NOT_BETWEEN:
                return BETWEEN; // 不在范围内 的取反是 在范围内

            default:
                // 对于其他 "阈值类"（如果未来有新增但未在此处处理的）或非阈值类，返回空
                return null;
        }
    }


    public String transMessage(String paramCode, String paramInfo) {
        return paramCode + StrUtil.EMPTY + (StrUtil.isBlank(paramInfo) ? msgFmt : String.format(msgFmt, paramInfo));
    }
}