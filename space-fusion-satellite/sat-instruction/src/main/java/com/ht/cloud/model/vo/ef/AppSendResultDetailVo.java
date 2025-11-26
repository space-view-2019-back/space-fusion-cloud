package com.ht.cloud.model.vo.ef;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class AppSendResultDetailVo {

    /**
     * 消息ID
     */
    private Long msgId;

    /**
     * 消息类型【
     * 1.指令未发送
     * 2.地面站点未应答
     * 3.指令后判判失败，如上注接收计数未+1
     * 4.指令发送成功
     * 】
     */
    private Integer messageType;

    /**
     * 消息时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime dateTime;

    /**
     * 消息内容
     */
    private String messageContent;

    public AppSendResultDetailVo(Long msgId, Integer messageType, LocalDateTime dateTime, String messageContent) {
        this.msgId = msgId;
        this.messageType = messageType;
        this.dateTime = dateTime;
        this.messageContent = messageContent;
    }

    public static AppSendResultDetailVo makeResult(RTelemetryPlanInstruction ety) {
        Integer messageType = ety.getSendStatus().getStatus();
//        Integer messageType = ety.getSendStatus().getEfStatus();
        return new AppSendResultDetailVo(ety.getId(), messageType, ObjectUtil.isNull(ety.getUpdateTime()) ? LocalDateTime.now() : ety.getUpdateTime(), ety.getSendDesc());
    }
}