package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Description:
 *
 * @author wh
 * @date 2021年07月26日
 */
@Getter
@AllArgsConstructor
public enum SecretKeyStatusEnum {

    NORMAL(1, "正常"),
    WAIT_REPLACE(2, "等待替换");

    private Integer status;
    private String desc;
}
