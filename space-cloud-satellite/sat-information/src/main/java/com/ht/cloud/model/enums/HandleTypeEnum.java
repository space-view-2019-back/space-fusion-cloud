package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author wh
 * @date 2021年05月24日
 */
@Getter
@AllArgsConstructor
public enum HandleTypeEnum {

    SATELLITE_MARK(1, "卫星标识"),
    INFORMATION_TYPE(2, "信息类别"),
    SRC_MARK(3, "信源地"),
    TAR_MARK(8, "目标地"),
    DATA_LENGTH(4, "数据域长度"),
    DATE_LENGTH(5, "日期"),
    TIME_LENGTH(6, "时间"),
    PACKAGE_SEQ(7, "包序号"),
    RESERVE(9, "保留字"),
    VERSION(10, "版本号"),
    ;

    private Integer type; // handleType
    private String desc; // 描述值
}
