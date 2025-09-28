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
    INIT(0),


    /**
     * 1: 草稿
     */
    DRAFT(1),


    /**
     * 2: 已评估
     */
    EVALUATED(2),

    /**
     * 3: 撤回
     */
    WITHDRAWN(3),

    /**
     * 5: 已归档
     */
    ARCHIVE(5),

    /**
     * 6: 待复核
     */
    REVIEW(6),

    /**
     * 7: 待被评人确认
     */
    TO_BE_USER_CONFIRM(7),

    /**
     * 8: 被评人有异议
     */
    USER_DISAGREE(8),

    ;

    @EnumValue
    @JsonValue
    private final Integer status;   // 模板类型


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

}
