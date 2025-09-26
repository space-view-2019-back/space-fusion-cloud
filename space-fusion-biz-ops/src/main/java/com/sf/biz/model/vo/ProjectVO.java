package com.sf.biz.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 项目详情VO
 *
 * @author Wh
 * @since 2025-09-22
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectVO {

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
     * 项目的唯一业务编号
     */
    private String projectNumber;

    /**
     * 该项目记录的编制人姓名
     */
    private String creatorUserId;

    /**
     * 记录的创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate creationDate;

    /**
     * 描述项目的一些关键属性或标签
     */
    private String projectAttributes;

    /**
     * 项目的经费来源，例如：国家拨款、自筹等
     */
    private String fundingSource;

    /**
     * 项目的最终用户或客户名称
     */
    private String customerName;

    /**
     * 项目立项的依据、背景文件或政策
     */
    private String establishmentBasis;

    /**
     * 项目的负责人ID
     */
    private Long projectLeaderId;

    /**
     * 项目负责人姓名
     */
    private String projectLeaderName;

    /**
     * 项目的预计研制周期
     */
    private String developmentCycle;

    /**
     * 项目完成后需要交付的成果物清单或描述
     */
    private String deliverables;

    /**
     * 项目的正式启动日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startTime;

    /**
     * 项目所属的类别，例如：型号、武器装备、技术服务
     */
    private String projectCategory;

    /**
     * 项目的详细背景介绍
     */
    private String projectBackground;

    /**
     * 其他需要补充说明的事项
     */
    private String otherNotes;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /**
     * 创建人ID
     */
    private Long createdBy;

    /**
     * 创建人姓名
     */
    private String createdByName;

    /**
     * 更新时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    /**
     * 更新人ID
     */
    private Long updatedBy;

    /**
     * 更新人姓名
     */
    private String updatedByName;
}
