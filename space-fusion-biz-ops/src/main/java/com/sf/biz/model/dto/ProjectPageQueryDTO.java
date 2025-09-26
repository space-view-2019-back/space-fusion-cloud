package com.sf.biz.model.dto;

import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 项目分页查询DTO
 *
 * @author Wh
 * @since 2025-09-22
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectPageQueryDTO {

    /**
     * 页码
     */
    @Min(value = 1, message = "页码必须大于0")
    @Builder.Default
    private Integer pageNum = 1;

    /**
     * 每页大小
     */
    @Min(value = 1, message = "每页大小必须大于0")
    @Builder.Default
    private Integer pageSize = 10;

    /**
     * 项目名称（模糊查询）
     */
    private String projectName;

    /**
     * 项目编号（模糊查询）
     */
    private String projectNumber;

    /**
     * 项目类别（精确查询）
     */
    private String projectCategory;

    /**
     * 项目负责人ID（精确查询）
     */
    private Long projectLeaderId;

    /**
     * 客户名称（模糊查询）
     */
    private String customerName;

    /**
     * 经费来源（精确查询）
     */
    private String fundingSource;

    /**
     * 创建时间开始（范围查询）
     */
    private LocalDate creationDateStart;

    /**
     * 创建时间结束（范围查询）
     */
    private LocalDate creationDateEnd;

    /**
     * 启动时间开始（范围查询）
     */
    private LocalDate startTimeStart;

    /**
     * 启动时间结束（范围查询）
     */
    private LocalDate startTimeEnd;

    /**
     * 排序字段（createdAt, updatedAt, projectName, startTime）
     */
    @Builder.Default
    private String orderBy = "updatedAt";

    /**
     * 排序方向（asc, desc）
     */
    @Builder.Default
    private String orderDirection = "desc";
}
