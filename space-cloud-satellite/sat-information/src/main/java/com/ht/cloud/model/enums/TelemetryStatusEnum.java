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
public enum TelemetryStatusEnum {

    END(0, "结束"),
    START(1, "开始"),
    SUSPEND(2, "暂停");

    private Integer status;
    private String desc;
}
