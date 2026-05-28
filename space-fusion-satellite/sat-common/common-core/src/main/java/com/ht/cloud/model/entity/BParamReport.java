package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.model.enums.ReportQueueStatusEnum;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * <p>
 * 
 * </p>
 *
 * @author Wh
 * @since 2026-05-20
 */
@Data
@TableName("b_param_report")
public class BParamReport implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 报表队列ID
     */
    private Long reportQueueId;

    /**
     * 报表名称
     */
    private String reportName;

    /**
     * 报表描述
     */
    private String reportDesc;

    /**
     * 报表内容
     */
    private String reportContent;

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 分享人集合，可存储用户ID
     */
    private String sharedUsers;

    /**
     * 报表数据，用于回填报表内容
     */
    private String reportData;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 状态，0-排队中 1-生成中 2-已完成 3-失败 4-已取消
     */
    private ReportQueueStatusEnum status;

    /**
     * 生成进度（百分比）
     */
    private BigDecimal progressPercent;

    /**
     * 描述
     */
    private String description;

    /**
     * 报表条件
     */
    private String reportCondition;

}
