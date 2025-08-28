package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.TelemetryLogType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2021-06-02
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class STelemetryPlanLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 雪花ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 圈次ID
     */
    private Long telemetryPlanId;

    /**
     * 队列历史日志
     */
    private String logInfo;

    /**
     * 日志类型
     */
    private TelemetryLogType type;

    /**
     * 插入时间
     */
    private LocalDateTime insertTime;

    public STelemetryPlanLog(Long telemetryPlanId, String logInfo, TelemetryLogType type) {
        this.telemetryPlanId = telemetryPlanId;
        this.logInfo = logInfo;
        this.type = type;
        this.insertTime = LocalDateTime.now();
    }
}
