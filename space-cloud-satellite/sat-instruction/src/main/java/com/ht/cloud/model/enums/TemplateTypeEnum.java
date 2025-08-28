package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TemplateTypeEnum {
    DATA_TRANSMISSION_TEMPLATE(1, "数传指令模板"),
    IMAGING_TEMPLATE(2, "成像指令模板"),
    OTHERS_TEMPLATE(3, "其它指令模板");

    private Integer type;
    private String description;
}