package com.sf.biz.model.dto.ops;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.biz.model.entity.BProjects;
import com.sf.biz.model.enums.ProjectTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 经营管理总览 - 项目总览明细分页查询参数
 *
 * @author Wh
 * @since 2026-11-23
 */
@Schema(description = "经营管理总览-项目总览明细分页查询参数")
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class OpsProjectTableQueryDTO extends Page<BProjects> {

    @Schema(description = "关键字，非必填；按项目名称、项目编号模糊匹配")
    private String projectQuery;

    @Schema(description = "项目类型，非必填；1-开拓项目，2-立项项目")
    private ProjectTypeEnum projectType;

    @Schema(description = "业务类型，非必填；字典值，精确匹配")
    private String businessType;

    @Schema(description = "预算年度，非必填；默认当前年")
    private Integer budgetYear;

    /**
     * 预算数据口径，服务端固定为 1-项目预算，不对外暴露
     */
    @JsonIgnore
    private Integer budgetDataScope;

}
