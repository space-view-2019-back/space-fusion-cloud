package com.sf.biz.model.vo.budget;

import com.sf.biz.model.entity.BBudgetTemplate;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 项目预算模板列表项
 *
 * @author Wh
 * @since 2026-11-16
 */
@Schema(description = "项目预算模板列表项")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BudgetTemplateVO {

    @Schema(description = "模板ID")
    private Long id;

    @Schema(description = "模板名称，唯一")
    private String name;

    @Schema(description = "模板说明")
    private String remark;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "适用项目类型：1-开拓项目，2-立项项目，空-通用")
    private Integer projectType;

    @Schema(description = "适用项目类型名称")
    private String projectTypeName;

    @Schema(description = "添加时间")
    private LocalDateTime createdAt;

    @Schema(description = "添加人ID")
    private Long createdBy;

    @Schema(description = "修改时间")
    private LocalDateTime updatedAt;

    @Schema(description = "修改人ID")
    private Long updatedBy;

    public static BudgetTemplateVO transVO(BBudgetTemplate template) {
        BudgetTemplateVO vo = new BudgetTemplateVO();
        vo.setId(template.getId());
        vo.setName(template.getName());
        vo.setRemark(template.getRemark());
        vo.setSort(template.getSort());
        if (template.getProjectType() != null) {
            vo.setProjectType(template.getProjectType().getCode());
            vo.setProjectTypeName(template.getProjectType().getLabel());
        }
        vo.setCreatedAt(template.getCreatedAt());
        vo.setCreatedBy(template.getCreatedBy());
        vo.setUpdatedAt(template.getUpdatedAt());
        vo.setUpdatedBy(template.getUpdatedBy());
        return vo;
    }

}
