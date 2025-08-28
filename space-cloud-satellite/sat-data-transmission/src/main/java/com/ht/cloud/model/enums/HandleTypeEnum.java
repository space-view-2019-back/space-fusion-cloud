package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-04-09
 **/

@Getter
@AllArgsConstructor
public enum HandleTypeEnum {
    FRAME_LENGTH(0, "遥测帧长度"),
    FIXED_VALUE(1, "固定值"),
    VIRTUAL_CHANNEL(2, "虚拟信道标识符"),
    VIRTUAL_CHANNEL_FRAME_COUNT(3, "虚拟信道帧计数"),
    PLAYBACK_ADDRESS(4, "回放地址"),
    EFFECTIVE_DATA(5, "有效数据域"),
    ERROR_CONTROL_CODE(6, "差错控制域"),
    PLAYBACK_FLAG(7, "回放标志"),
    ANALYSIS_CONFIG(8, "解析配置");

    /**
     * handleType
     */
    private Integer type;

    /**
     * 描述值
     */
    private String desc;
}
