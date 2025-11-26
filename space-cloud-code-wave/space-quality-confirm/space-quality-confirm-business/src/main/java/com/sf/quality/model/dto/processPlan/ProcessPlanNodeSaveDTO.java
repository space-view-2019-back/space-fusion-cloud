package com.sf.quality.model.dto.processPlan;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 流程策划节点保存DTO
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessPlanNodeSaveDTO {
    /**
     * 节点ID（更新时可选，新增时为空）
     */
    private Long id;

    /**
     * 节点序号
     */
    @NotNull(message = "节点序号不能为空")
    private Integer sequence;

    /**
     * 节点编码
     */
    @NotNull(message = "节点编码不能为空")
    private String code;

    /**
     * 节点名称
     */
    @NotBlank(message = "节点名称不能为空")
    private String name;

    /**
     * 节点关联流程List
     */
    @Valid
    @NotEmpty(message = "节点关联流程不能为空")
    private List<ProcessPlanNodeJoinSaveDTO> processPlanNodeJoinList;
} 