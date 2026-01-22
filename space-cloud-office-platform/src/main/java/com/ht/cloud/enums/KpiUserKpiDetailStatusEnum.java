package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.sf.core.exception.InvalidParamException;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum KpiUserKpiDetailStatusEnum {

    /**
     * 0: 初始化
     */
    INIT(0, "初始化"),


    /**
     * 1: 草稿
     */
    DRAFT(1, "草稿"),


    /**
     * 2: 已评估
     */
    EVALUATED(2, "已评估"),

    /**
     * 3: 撤回
     */
    WITHDRAWN(3, "撤回"),

    /**
     * 5: 已归档
     */
    ARCHIVE(5, "已归档"),

    /**
     * 6: 待复核
     */
    REVIEW(6, "待复核"),

    /**
     * 7: 待被评人确认
     */
    TO_BE_USER_CONFIRM(7, "待被评人确认"),

    /**
     * 8: 被评人有异议
     */
    USER_DISAGREE(8, "被评人有异议"),

    ;

    @EnumValue
    @JsonValue
    private final Integer status;   // 模板类型

    private final String desc;


    @JsonCreator
    public static KpiUserKpiDetailStatusEnum getEnum(Integer status) {
        KpiUserKpiDetailStatusEnum[] enums = KpiUserKpiDetailStatusEnum.values();
        for (KpiUserKpiDetailStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

    /**
     * 评估限制校验方法，只能传 1: 草稿 2: 已评估
     */
    public static void validCommentEvaluate(KpiUserKpiDetailStatusEnum status) {
        if (!status.equals(DRAFT) && !status.equals(EVALUATED)) {
            throw new InvalidParamException("只能草稿或提交，请联系管理员！");
        }
    }

    /**
     * 转换成进度描述
     */
    public static String convertProgressDesc(KpiUserKpiDetailStatusEnum status) {
        if (status == null) {
            return "状态错误";
        }
       // switch通过 desc获取中文
        switch (status) {
            case INIT:
            case DRAFT:
            case WITHDRAWN:
                return "待评估";
            case EVALUATED:
            case ARCHIVE:
                return "已评估";
            case REVIEW:
                return "待复核";
            case TO_BE_USER_CONFIRM:
                return "待被评人确认";
            case USER_DISAGREE:
                return "被评人有异议";
            default:
                return "未知";
        }
    }

    /**
     * 是否已评估状态
     */
    public static boolean whetherEvaluated(KpiUserKpiDetailStatusEnum status) {
        return status.equals(KpiUserKpiDetailStatusEnum.EVALUATED)
                || status.equals(KpiUserKpiDetailStatusEnum.ARCHIVE)
                || status.equals(KpiUserKpiDetailStatusEnum.REVIEW)
                || status.equals(KpiUserKpiDetailStatusEnum.TO_BE_USER_CONFIRM)
                || status.equals(KpiUserKpiDetailStatusEnum.USER_DISAGREE);
    }

}
