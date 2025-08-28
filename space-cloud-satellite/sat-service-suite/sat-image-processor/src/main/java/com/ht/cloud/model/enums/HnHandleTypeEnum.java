package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum HnHandleTypeEnum {

    ASSIST_DATA(1, "辅助数据"),
    IMAGE_DATA(2, "图像数据"),
    SLICE_DATA(3, "切片数据");

    private int type;

    private String desc;
}
