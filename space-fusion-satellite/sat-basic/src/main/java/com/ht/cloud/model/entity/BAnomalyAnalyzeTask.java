package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.ht.cloud.model.enums.TaskProcessStatusEnum;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2025-07-23
 */
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_anomaly_analyze_task")
public class BAnomalyAnalyzeTask implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    private LocalDateTime endTime;

    /**
     * 处理状态（0未处理，1 处理中，2处理失败 3 处理成功）
     */
    private TaskProcessStatusEnum handleStatus;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 处理结束时间
     */
    private LocalDateTime handleEndTime;

    /**
     * 参数数量
     */
    private Integer paramCount;

    /**
     * 处理数量
     */
    private Integer handleCount;

    /**
     * 处理描述
     */
    private String handleDesc;

    public BAnomalyAnalyzeTask(Long satelliteId, LocalDateTime startTime, LocalDateTime endTime,Long loginId) {
        this.satelliteId = satelliteId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.handleStatus  = TaskProcessStatusEnum.PENDING;
        this.createdAt = LocalDateTime.now();
        this.createdBy = loginId;
    }
}
