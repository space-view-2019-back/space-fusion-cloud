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
    HANDLE_WAITING(0, 1, 0),
    BEFORE_JUDGE_ING(12, 1, 0),
    BEFORE_JUDGE_SUCCESS(13, 1, 1),
    SEND_SUCCESS(21, 2, 2),
    SEND_ERROR(22, 2, 3),
    STATION_SUCCESS(23, 2, 4),
    STATION_ERROR(24, 2, 5),
    AFTER_JUDGE_ERROR(34, 2, 0),
    HANDLE_SUCCESS(41, 3, 6),
    STOP_SEND(51, 0, 0),
    REMOVE(52, 0, 0),
    SKIP_SEND(53, 0, 0);

    @JsonValue
    @EnumValue
    private Integer status;

    /**
     * 消息类型【
     * 1.指令未发送
     * 2.指令发送失败
     * 3.指令发送成功
     * 】
     */
    private Integer efStatus;

    /**
     * 质量类型，参考：QualityTypeEnum
     */

    private Integer qualityType;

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
