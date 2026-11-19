package com.sf.biz.model.dto.budget;

import com.sf.biz.model.dto.BaseDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 项目预算模板保存参数（id为空新增，否则修改）
 *
 * @author Wh
 * @since 2026-11-16
 */
@Schema(description = "项目预算模板保存参数")
@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class SaveBudgetTemplateDTO extends BaseDTO {

    /**
     * 模板名称（必填，同一系统内唯一）
     */
    @Schema(description = "模板名称，必填且唯一，最长50字")
    @NotBlank(message = "模板名称不能为空")
    @Size(max = 50, message = "模板名称长度不能超过50字符")
    private String name;

    /**
     * 模板说明
     */
    @Schema(description = "模板说明，最长200字")
    @Size(max = 200, message = "模板说明长度不能超过200字符")
    private String remark;

    /**
     * 排序
     */
    @Schema(description = "排序，升序")
    private Integer sort;

    /**
     * 适用项目类型：1-开拓项目（预研），2-立项项目（型号），不传为通用
     */
    @Schema(description = "适用项目类型：1-开拓项目，2-立项项目")
    private Integer projectType;

}
