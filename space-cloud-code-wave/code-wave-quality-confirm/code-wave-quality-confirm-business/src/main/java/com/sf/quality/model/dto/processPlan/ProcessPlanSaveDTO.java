package com.sf.quality.model.dto.processPlan;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 流程策划保存DTO
 *
 * @author system
 * @since 2025-01-01
 */
@Data
@Accessors(chain = true)
public class ProcessPlanSaveDTO {
    /**
     * 流程策划ID（更新时必填，新增时可为空）
     */
    private Long id;

    /**
     * 流程策划名称
     */
    @NotBlank(message = "流程策划名称不能为空")
    private String name;


    private Long loginId;

    /**
     * 节点List
     */
    @Valid
    @NotEmpty(message = "流程策划节点不能为空")
    private List<ProcessPlanNodeSaveDTO> processPlanNodeList;

} 