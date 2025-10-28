package com.sf.form.model.dto.processPlan;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.IdUtil;
import com.sf.form.model.dto.DingTalkProcessNodeDTO;
import com.sf.form.model.entity.BWaveProcessPlan;
import com.sf.form.model.enums.ProcessBusTypeEnum;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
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