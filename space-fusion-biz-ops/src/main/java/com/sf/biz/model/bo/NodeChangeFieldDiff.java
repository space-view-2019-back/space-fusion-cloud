package com.sf.biz.model.bo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 合同节点变更字段差异
 * <p>
 * 变更记录中以 JSON 数组形式保存每一条「变更前后值」，便于前端直接渲染变更明细。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "合同节点变更字段差异")
public class NodeChangeFieldDiff implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 字段名（实体属性名，如 plannedDate）
     */
    @Schema(description = "字段名（实体属性名）")
    private String field;

    /**
     * 字段中文名（如 计划时间）
     */
    @Schema(description = "字段中文名")
    private String label;

    /**
     * 变更前值
     */
    @Schema(description = "变更前值")
    private Object before;

    /**
     * 变更后值
     */
    @Schema(description = "变更后值")
    private Object after;
}
