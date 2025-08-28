package com.ht.cloud.model.bo.datatransmission;

import lombok.Data;

/**
 * @program: sat-manager-cloud-automatic-service
 * @description: 虚拟信道的智能重传策略
 * @author: JiachengLai
 * @create: 2022-08-12
 **/

@Data
public class ChannelRetransmitStrategy {
    /**
     * 回放启用状态
     */
    private Boolean enable;

    /**
     * 虚拟信道号
     */
    private String channel;

    /**
     * 地址帧缺失重传阈值（地址缺失帧超过此阈值则进行数传重传）
     */
    private Integer lostThreshold;

    /**
     * 数传地址帧数量
     */
    private Integer addressFrameNum;

    /**
     * 各地址重传重试次数
     */
    private Integer retryCount;

    /**
     * 数据对应分区（十六进制）
     * 00代表平台区，01代表科学数据区，02代表定位数据区，03代表DCS载荷数据区
     */
    private String partition;

    /**
     * 重传指令虚拟信道识别字（十六进制）
     * 以QX为例：
     * X频段测控数传模块A	13H
     * X频段测控数传模块B	14H
     */
    private String insChannel;

}
