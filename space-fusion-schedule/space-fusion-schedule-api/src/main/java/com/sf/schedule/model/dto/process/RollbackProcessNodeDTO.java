package com.sf.schedule.model.dto.process;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 回退到上一个节点
 */
@Data
@NoArgsConstructor
public class RollbackProcessNodeDTO {

    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    private Long nodeId;

    /**
     * 前端不传
     */
    private Long loginId;

}
