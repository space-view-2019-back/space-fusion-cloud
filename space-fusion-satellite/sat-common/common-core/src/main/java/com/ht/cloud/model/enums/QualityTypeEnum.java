package com.ht.cloud.model.enums;


import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum QualityTypeEnum {

    /**
     * 遥测帧正确
     */
    TELEMETRY_FRAME_SUCCESS(0),

    /**
     * 前判正确（前）
     */
    BEFORE_JUDGE_SUCCESS(1),

    /**
     * 指令发送正确 （令）
     */
    INSTRUCTION_SEND_WAITING(21),


    /**
     * 指令发送正确 （令）
     */
    INSTRUCTION_SEND_SUCCESS(2),

    /**
     * 指令发送错误 （令）
     */
    INSTRUCTION_SEND_ERROR(3),

    /**
     * 地面站响应成功 （站）
     */
    STATION_ACK_SUCCESS(4),

    /**
     * 地面站响应失败（站）
     */
    STATION_ACK_ERROR(5),

    /**
     * 上注成功  (后)
     */
    HANDLE_SUCCESS(6),

    /**
     * 后判失败
     */
    AFTER_JUDGE_ERROR(61),

    /**
     * 参数异常 (警)
     */
    PARAM_EXCEPTION(7),

    ;

    @JsonValue
    @EnumValue
    private Integer type;

    @JsonCreator
    public static QualityTypeEnum Integer(Integer type) {
        QualityTypeEnum[] enums = QualityTypeEnum.values();
        for (QualityTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
