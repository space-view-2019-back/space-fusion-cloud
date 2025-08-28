package com.ht.cloud.model.bo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description: 数传任务消息体
 * @author: JiachengLai
 * @create: 2022-05-30
 **/

@Data
public class DataTransmissionMessageBO {

    /**
     * 1-数传帧数据
     * 2-数传结束通知
     */
    private Integer type;

    /**
     * 数传任务id
     */
    private Long taskId;

    /**
     * 帧内容
     */
    private String frame;

    /**
     * 数传数据时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime time;

    /**
     * 构建帧对象
     */
    public static DataTransmissionMessageBO makeFrame(String frame, LocalDateTime time) {
        DataTransmissionMessageBO messageBO = new DataTransmissionMessageBO();
        messageBO.setType(1);
        messageBO.setFrame(frame);
        messageBO.setTime(time);
        return messageBO;
    }

    /**
     * 构建接收结束通知
     */
    public static DataTransmissionMessageBO makeEndNotification(Long taskId) {
        DataTransmissionMessageBO messageBO = new DataTransmissionMessageBO();
        messageBO.setType(2);
        messageBO.setTaskId(taskId);
        return messageBO;
    }

    /**
     * 是否是接收结束通知
     */
    public Boolean isEndNotification() {
        return this.type == 2;
    }
}
