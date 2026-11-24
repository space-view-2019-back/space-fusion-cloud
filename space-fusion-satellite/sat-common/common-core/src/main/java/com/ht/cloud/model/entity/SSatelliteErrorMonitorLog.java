package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 卫星异常参数监视记录
 * </p>
 *
 * @author wh
 * @since 2026-11-03
 */
@Data
@TableName("s_satellite_error_monitor_log")
public class SSatelliteErrorMonitorLog implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 卫星ID
     */
    @TableField("satellite_id")
    private Long satelliteId;

    /**
     * 参数消息
     */
    @TableField("param_info")
    private String paramInfo;

    /**
     * 监视结果
     */
    @TableField("monitor_result")
    private String monitorResult;

    /**
     * 创建时间
     */
    @TableField("create_at")
    private LocalDateTime createAt;

    /**
     * 提示词
     */
    @TableField("prompt")
    private String prompt;
}
