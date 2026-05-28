package com.ht.cloud.model.vo.report;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.ht.cloud.model.enums.ReportQueueStatusEnum;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 参数报表详情VO
 *
 * @author Wh
 * @since 2026-05-25
 */
@Data
public class ParamReportDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 报表ID
     */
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
     * 报表摘要
     */
    private String reportDesc;


    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 卫星名称
     */
    private String satelliteName;


    /**
     * 分享人集合JSON
     */
    private List<Long> sharedUsers;

    @JsonIgnore
    private String sharedUserInfo;

    /**
     * 队列状态
     */
    private ReportQueueStatusEnum status;

    /**
     * 生成进度百分比
     */
    private BigDecimal progressPercent;

    /**
     * 是否已完成
     */
    private Boolean completed;

    /**
     * 创建人ID
     */
    private Long createdBy;

    /**
     * 创建人名称
     */
    private String createdUser;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;


    /**
     * 分享人名称列表
     */
    private List<String> sharedUserList;

}