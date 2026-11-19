package com.sf.biz.model.dto.budget;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.entity.BBudgetTemplate;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 项目预算模板分页查询参数
 *
 * @author Wh
 * @since 2026-11-16
 */
@Schema(description = "项目预算模板分页查询参数")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryBudgetTemplateDTO extends Page<BBudgetTemplate> {

    /**
     * 模板名称（模糊查询）
     */
    @Schema(description = "模板名称，模糊查询")
    private String name;

    /**
     * 适用项目类型：1-开拓项目，2-立项项目
     */
    @Schema(description = "适用项目类型：1-开拓项目，2-立项项目")
    private Integer projectType;

}
