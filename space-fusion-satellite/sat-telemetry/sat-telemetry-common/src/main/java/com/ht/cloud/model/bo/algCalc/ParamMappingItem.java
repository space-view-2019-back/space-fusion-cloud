package com.ht.cloud.model.bo.algCalc;

import lombok.Data;

/**
 * paramMapping 约定格式的单条映射配置
 * JSON示例：{ "fieldName": "batVoltage", "code": "NS0001", "type": "BigDecimal" }
 * 带单位示例：{ "fieldName": "wheelSpeed", "code": "NS0010", "type": "BigDecimal", "stripUnit": true }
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

    /**
     * 是否需要去除单位后缀。
     * 为 true 时，从原始值中提取前置数字部分，忽略后缀单位（如"转/分"、"nT"、"°C"等）。
     * 旧配置不含此字段时反序列化为 null，视同不去单位，完全向下兼容。
     */
    private Boolean stripUnit;
}
