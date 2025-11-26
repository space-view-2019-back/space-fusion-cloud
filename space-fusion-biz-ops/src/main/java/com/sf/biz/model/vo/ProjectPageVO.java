package com.sf.biz.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.core.model.enums.SfProcessStatusEnum;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 项目分页查询VO
 *
 * @author Wh
 * @since 2025-09-22
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectPageVO {

    /**
     * 项目ID
     */
    private Long id;

    /**
     * 项目的全称
     */
    private String projectName;

    /**
     * 项目的缩写或简称
     */
    private String projectAbbreviation;

    /**
     * 项目的预计研制周期
     */
    private String developmentCycle;

    /**
     * 项目的唯一业务编号
     */
    private String projectNumber;

    /**
     * 项目所属的类别
     */
    private String projectCategory;

    /**
     * 项目的负责人ID
     */
    private Long projectLeaderId;

    /**
     * 项目负责人姓名
     */
    private String projectLeaderName;

    /**
     * 项目的最终用户或客户名称
     */
    private String customerName;

    /**
     * 项目的经费来源
     */
    private String fundingSource;

    /**
     * 项目的正式启动日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startTime;

    /**
     * 记录的创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate creationDate;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    /**
     * 是否来源于同步数据
     */
    private boolean fromSync;

    /**
     * 流程ID
     */
    private Long processId;

    /**
     * 版本ID
     */
    private Long versionId;

    /**
     * 审批状态
     */
    private SfProcessStatusEnum processStatus;

    /**
     * 流程锁定
     */
    private boolean processLock;


}
