package com.sf.biz.model.vo.dict;

import com.sf.biz.model.enums.CustomDictTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 自定义字典列表项
 *
 * @author Wh
 * @since 2026-11-10
 */
@Schema(description = "自定义字典列表项")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomDictVO {

    /**
     * 字典ID
     */
    @Schema(description = "字典ID")
    private Long id;

    /**
     * 字典名称
     */
    @Schema(description = "字典名称")
    private String name;

    /**
     * 字典标签
     */
    @Schema(description = "字典标签，全局唯一")
    private String label;

    /**
     * 字典值
     */
    @Schema(description = "字典值")
    private String value;

    /**
     * 字典值类型：1-文本类型 2-下拉列表 3-对象类
     */
    @Schema(description = "字典值类型：1-文本类型 2-下拉列表 3-对象类")
    private CustomDictTypeEnum type;

}
