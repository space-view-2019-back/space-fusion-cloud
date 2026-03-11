package com.ht.cloud.thread.algorithmCalculator;

import lombok.Data;

/**
 * paramMapping 约定格式的单条映射配置
 * JSON示例：{ "fieldName": "batVoltage", "code": "NS0001", "type": "BigDecimal" }
 */
@Data
public class ParamMappingItem {

    /**
     * 目标对象的字段名
     */
    private String fieldName;

    /**
     * 遥测参数编码
     */
    private String code;

    /**
     * 字段类型，支持：BigDecimal、String
     */
    private String type;

    /**
     * 描述
     */
    private String description;
}
