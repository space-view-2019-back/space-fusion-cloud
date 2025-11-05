package com.sf.quality.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 类型枚举
 * 
 * @author CodeWave
 * @since 2025-01-01
 */
@Getter
@AllArgsConstructor
public enum ProcessPlanExecutionNodeStatusEnum {

    /**
     * 0发布失败
     */
    RELEASE_FAIL(0, "发布失败"),

    /**
     * 1发布成功
     */
    RELEASE_SUCCESS(1, "发布成功"),

    /**
     * 2开启流程成功
     */
    OPEN_PROCESS_SUCCESS(2, "开启流程成功");



    @EnumValue
    @JsonValue
    private final Integer code;
    private final String description;


}
