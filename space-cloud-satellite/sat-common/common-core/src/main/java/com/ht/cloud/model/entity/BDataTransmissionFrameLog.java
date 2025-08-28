package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-10-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class BDataTransmissionFrameLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 虚拟信道标识
     */
    private String virtualChannelCode;

    /**
     * 虚拟信道标识名称
     */
    private String virtualChannelName;

    /**
     * 前一有效帧序号
     */
    private Long preFrameCount;

    /**
     * 后一有效帧序号
     */
    private Long nextFrameCount;

    /**
     * 前一有效帧地址
     */
    private String preFrameAddress;

    /**
     * 后一有效帧地址
     */
    private String nextFrameAddress;

    /**
     * 数据插入时间
     */
    private LocalDateTime insertTime;

    /**
     * 是否重传标识，true-已重传 false-未重传
     */
    private Boolean retransmitFlag;

    /**
     * 数据重传时间
     */
    private LocalDateTime retransmitTime;

    /**
     * 两问题帧之间的序号差
     */
    private Long frameCountDifferentValue;

    /**
     * 排序
     */
    private Long sort;

    /**
     * 数传任务id
     */
    private Long dataTransmissionTaskId;

    /**
     * 1-正确段 2-缺失段
     */
    private Integer type;

    /**
     * 数传文件路径
     */
    private String datFilePath;
}
