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

/*==============这个考虑后面直接从配置文件读取，现在先写死,主要用在钉钉卡片=======================*/
public enum SystemCodeEnum {


    /**
     * 星云办公
     */
    OFFICE_PLATFORM(0,"space-cloud-office-platform"),

    /**
     * 科研生产计划
     */
    PRODUCTION_PLANNING(1,"space-fusion-production-planning"),

    /**
     * 数字化看板
     */
    DIGITAL_BOARD(2,"space-cloud-wfms"),

    /**
     * 考试
     */
    EXAM(3,"space-cloud-office-platform"),

    /**
     * 绩效
     */
    KPI(4,"space-cloud-office-platform"),

    /**
     * 证书复审
     */
    CERTIFICATE_REVIEW(5,"space-cloud-office-platform"),

    /**
     * 劳动合同到期
     */
    CONTRACT_EXPIRED(6,"space-cloud-office-platform"),

    /**
     * 低代码流程审批
     */
    CODE_WAVE_PROCESS(7,"space-cloud-office-platform"),

    /**
     * 质量确认
     */
    QUALITY_CONFIRM(8,"quality-confirm"),

    /**
     * 知识库文件审批
     */
    RAG_FILE_ACCESS_APPROVE(9,"space-cloud-office-platform"),
    ;

    @JsonValue
    @EnumValue
    private Integer type;

    private String code;

    @JsonCreator
    public static SystemCodeEnum getEnumByType(Integer type) {
        SystemCodeEnum[] enums = SystemCodeEnum.values();
        for (SystemCodeEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @JsonCreator
    public static SystemCodeEnum getEnumByCode(String code) {
        SystemCodeEnum[] enums = SystemCodeEnum.values();
        for (SystemCodeEnum temp : enums) {
            if (temp.code.equals(code)) {
                return temp;
            }
        }
        return null;
    }


}
