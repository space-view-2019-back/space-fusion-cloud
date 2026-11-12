package com.sf.biz.model.dto.project;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.enums.ProjectTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 项目分页查询DTO
 *
 * @author Wh
 * @since 2025-09-22
 */
@Schema(description = "项目分页查询DTO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectPageQueryDTO extends Page<BProjects> {


    /**
     * 关键字
     * <p>非必填；按项目名称、项目编号模糊匹配</p>
     */
    @Schema(description = "关键字，非必填；按项目名称、项目编号模糊匹配")
    private String projectQuery;

    /**
     * 项目类型
     * <p>非必填；枚举：1-开拓项目，2-立项项目</p>
     */
    @Schema(description = "项目类型，非必填；枚举：1-开拓项目，2-立项项目")
    private ProjectTypeEnum projectType;

    /**
     * 业务类型
     * <p>非必填；字典值，精确匹配</p>
     */
    @Schema(description = "业务类型，非必填；字典值，精确匹配")
    private String businessType;

    /**
     * 项目类型属性
     * <p>非必填；字典值，精确匹配</p>
     */
    @Schema(description = "项目类型属性，非必填；字典值，精确匹配")
    private String projectTypeAttr;

    /**
     * 项目类别
     * <p>非必填；字典值，精确匹配</p>
     */
    @Schema(description = "项目类别，非必填；字典值，精确匹配")
    private String projectCategory;

    /**
     * 经费渠道
     * <p>非必填；精确匹配</p>
     */
    @Schema(description = "经费渠道，非必填；精确匹配")
    private String fundingChannel;

    /**
     * 项目负责人
     * <p>非必填；人员ID，精确匹配</p>
     */
    @Schema(description = "项目负责人人员ID，非必填；精确匹配")
    private Long projectLeaderId;


}
