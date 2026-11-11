package com.sf.biz.model.dto.dict;

import com.sf.biz.model.enums.CustomDictTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 自定义字典保存参数（新增/修改）
 *
 * @author Wh
 * @since 2026-11-10
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaveCustomDictDTO {

    /**
     * 字典ID，为空表示新增
     */
    private Long id;

    /**
     * 字典名称
     */
    @NotBlank(message = "字典名称必填")
    private String name;

    /**
     * 字典标签
     */
    @NotBlank(message = "字典标签必填")
    private String label;

    /**
     * 字典值
     */
    @NotBlank(message = "字典值必填")
    private String value;

    /**
     * 字典值类型：1-文本类型 2-下拉列表 3-对象类
     */
    @NotNull(message = "字典值类型必填")
    private CustomDictTypeEnum type;

}
