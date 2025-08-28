package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Description:
 *
 * @author wh
 * @date 2022年05月19日
 */
@Getter
@AllArgsConstructor
public enum InformationSubTypeEnum {

    /**
     * 数传信息的类型
     */
    DATA_FRAME_COUNT("data_trans", 101, "数传帧数量"),
    DATA_FRAME_DATA("data_trans", 102, "数传帧内容"),
    DATA_FRAME_QUALITY("data_trans", 103, "数传帧质量"),
    DATA_FRAME_TIME("data_trans", 104, "数传帧时间");

    private String code;
    private Integer handleType;
    private String desc;

    public static InformationSubTypeEnum getEnum(String code, Integer handleType) {
        for (InformationSubTypeEnum enums : InformationSubTypeEnum.values()) {
            if (enums.getCode().equals(code) && enums.getHandleType().equals(handleType)) {
                return enums;
            }
        }
        return null;
    }
}
