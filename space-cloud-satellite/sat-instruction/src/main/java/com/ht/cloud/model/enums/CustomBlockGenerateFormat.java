package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum CustomBlockGenerateFormat {

    ELONGATE_BLOCK_DATA(1, "变长程控数据块格式"),
    LOAD_LONG_BLOCK_DATA(2, "载荷专用加长数据块格式");

    private Integer type;
    private String description;
}