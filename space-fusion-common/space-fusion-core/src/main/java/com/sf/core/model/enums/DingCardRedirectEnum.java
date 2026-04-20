package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户状态Enum
 */
@Getter
@AllArgsConstructor
public enum DingCardRedirectEnum {

    /**
     * 默认路由
     */
    DEFAULT("DEFAULT"),


    /**
     * 流程审批
     */
    PROCESS_APPLY("PROCESS_APPLY"),

    /**
     * 安全考试
     */
    SECURE_EXAM("NOTIFY"),


    /**
     * KPI考核
     */
    KPI_COMMENT("KPI_COMMENT"),

    /**
     * 培训
     */
    TRAINING("TRAINING"),


    /**
     * 科研生成计划
     */
    PRODUCTION_PLANNING("PRODUCTION_PLANNING"),

    /**
     * 数字化看板
     */
    DIGITAL_BOARD("DIGITAL_BOARD"),

    /**
     * 考试
     */
    EXAM("EXAM"),

    /**
     * 绩效
     */
    KPI("KPI"),

    /**
     * 证书复审
     */
    CERTIFICATE_REVIEW("CERTIFICATE_REVIEW"),

    /**
     * 劳动合同到期
     */
    CONTRACT_EXPIRED("CONTRACT_EXPIRED"),

    /**
     * 低代码流程审批
     */
    CODE_WAVE_PROCESS("CODE_WAVE_PROCESS"),

    /**
     * 质量确认
     */
    QUALITY_CONFIRM("QUALITY_CONFIRM"),

    /**
     * RAG文件访问审批
     */
    RAG_FILE_ACCESS_APPROVE("RAG_FILE_ACCESS_APPROVE")
    ;

    @JsonValue
    @EnumValue
    private String type;

    @JsonCreator
    public static DingCardRedirectEnum getEnumByType(String type) {
        DingCardRedirectEnum[] enums = DingCardRedirectEnum.values();
        for (DingCardRedirectEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }




}
