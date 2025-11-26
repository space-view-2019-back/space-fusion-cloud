package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum InstructionStatusEnum {

    /**
     * 0-等待处理
     * 12-前判中 13-前判通过
     * 21-指令发送成功 22-指令发送失败 23-地面站响应成功 24-地面站响应失败
     * 33-后判成功 34-后判失败
     * 41-上注成功
     * 51-终止发送
     * 52-移除
     * 53 跳过发送
     */
    HANDLE_WAITING(0,  QualityTypeEnum.TELEMETRY_FRAME_SUCCESS),
    BEFORE_JUDGE_ING(12,  QualityTypeEnum.TELEMETRY_FRAME_SUCCESS),
    BEFORE_JUDGE_SUCCESS(13,  QualityTypeEnum.BEFORE_JUDGE_SUCCESS),
    SEND_WAITING(21, QualityTypeEnum.INSTRUCTION_SEND_WAITING),

    STATION_SUCCESS(23, QualityTypeEnum.STATION_ACK_SUCCESS),
    STATION_ERROR(24,  QualityTypeEnum.STATION_ACK_ERROR),

    SEND_SUCCESS(25,  QualityTypeEnum.INSTRUCTION_SEND_SUCCESS),
    SEND_ERROR(26,  QualityTypeEnum.INSTRUCTION_SEND_SUCCESS),

    AFTER_JUDGE_ERROR(34, QualityTypeEnum.AFTER_JUDGE_ERROR),
    HANDLE_SUCCESS(41, QualityTypeEnum.HANDLE_SUCCESS),

    STOP_SEND(51, QualityTypeEnum.TELEMETRY_FRAME_SUCCESS),
    REMOVE(52,  QualityTypeEnum.TELEMETRY_FRAME_SUCCESS),
    SKIP_SEND(53,  QualityTypeEnum.TELEMETRY_FRAME_SUCCESS);

    @JsonValue
    @EnumValue
    private Integer status;

    /**
     * 质量类型，参考：QualityTypeEnum
     */
    private QualityTypeEnum qualityType;


    @JsonCreator
    public static InstructionStatusEnum getEnum(Integer status) {
        InstructionStatusEnum[] enums = InstructionStatusEnum.values();
        for (InstructionStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

    public static boolean isSend(InstructionStatusEnum sendStatus) {
        return sendStatus.getStatus() < HANDLE_SUCCESS.getStatus();
    }
}
