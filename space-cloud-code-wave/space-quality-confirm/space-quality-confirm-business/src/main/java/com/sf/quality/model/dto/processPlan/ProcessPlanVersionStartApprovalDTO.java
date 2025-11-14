package com.sf.quality.model.dto.processPlan;

import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 流程策划版本创建请求DTO
 *
 * @author system
 * @since 2025-01-15
 */
@Data
@Accessors(chain = true)
public class ProcessPlanVersionStartApprovalDTO {

    /**
     * 版本id
     */
    @NotNull(message = "版本id不能为空")
    private Long versionId;

    /**
     * 节点信息
     */
    @Valid
    @NotEmpty(message = "节点信息不能为空")
    List<SfProcessNodeVo> nodeVos;
}
