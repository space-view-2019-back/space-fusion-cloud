package com.sf.biz.model.dto.dict;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 自定义字典按标签批量查询参数
 *
 * @author Wh
 * @since 2026-11-12
 */
@Schema(description = "自定义字典按标签批量查询参数")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QueryCustomDictByLabelDTO {

    /**
     * 字典标签集合
     */
    @NotEmpty(message = "字典标签不能为空")
    @Schema(description = "字典标签集合，必填，至少一项", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<String> labelList;

}
