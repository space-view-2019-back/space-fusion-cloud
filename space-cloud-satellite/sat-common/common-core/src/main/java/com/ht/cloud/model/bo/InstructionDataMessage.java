package com.ht.cloud.model.bo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InstructionDataMessage implements Serializable {

    /**
     *
     */
    private static final long serialVersionUID = 1L;

    /**
     * 上注指令的遥测圈次id
     */
    private Long telemetryPlanId;

    /**
     * 是否为上注圈次
     */
    @Builder.Default
    private Boolean isUploadFlag = false;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 供应商ID
     */
    private Long providerId;

    /**
     * 卫星名字
     */
    private String satelliteName;

    /**
     * 指令原内容
     */
    private String rawContent;

    /**
     * 指令描述
     */
    private String description;

    /**
     * 队列异常描述
     */
    private String queueDesc;

    /**
     * 1-自动上注 2-手动上注
     */
    private Integer sendType;


    /**
     * 0-等待处理
     * 11-等待前判 12-前判中 13-前判通过 14-前判失败
     * 21-等待发送 22-发送中 23-发送成功 24-发送失败
     * 31-等待后判 32-后判中 33-后判成功 34-后判失败
     */
    private Integer sendStatus;

    /**
     * 上注指令的遥测圈次指令id
     */
    private Long telemetryPlanInstructionId;

}
