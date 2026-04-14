package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BOfficialRelease;
import com.ht.cloud.model.entity.BOfficialReview;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TemplateTypeEnum {

    /**
     * 0 - 发文模板
     * 表示模板类型为发文模板。
     */
    OFFICIAL_RELEASE(0, BOfficialRelease.class),

    /**
     * 1 - 传阅模板
     * 表示模板类型为传阅模板。
     */
    CIRCULATION(1, BOfficialReview.class),

    /**
     * 2 - 会议审批
     * 表示模板类型为会议审批模板。
     */
    MEETING(2, BMeeting.class),

    /**
     * 3 - 科研生产计划
     */
    PRODUCTION_PLANNING(3, BMeeting.class),

    /**
     * 4 - 数字化看板
     */
    DIGITAL_BOARD(4, BMeeting.class),

    /**
     * 5 - 经营管理系统
     */
    BIZ_OPS(5, BMeeting.class),

    /**
     * 6 - 质量确认系统
     */
    QUALITY_CONFIRM(6, BMeeting.class),

    /**
     * 7 - 知识库文件可访问审批
     */
    RAG_FILE_ACCESS_APPROVE(7, BMeeting.class),
    ;

    @EnumValue
    @JsonValue
    private final Integer type;   // 模板类型

    private final Class<?> tClass;   // 模板类型

    @JsonCreator
    public static TemplateTypeEnum getEnum(Integer type) {
        TemplateTypeEnum[] enums = TemplateTypeEnum.values();
        for (TemplateTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
