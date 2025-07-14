package com.wfms.dto.process;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class RemoveBranchProcessNodeDTO {

    /**
     * 主键-int8雪花算法
     */
    @NotNull(message = "分支ID")
    private Long branchId;

    @NotNull(message = "节点ID")
    private Long groupNodeId;

}
