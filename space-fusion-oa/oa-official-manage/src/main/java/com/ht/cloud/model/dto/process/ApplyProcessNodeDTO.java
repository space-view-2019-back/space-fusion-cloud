package com.ht.cloud.model.dto.process;

import com.ht.cloud.enums.ProcessStatusEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ApplyProcessNodeDTO {

    /**
     * 节点ID
     */
    @NotNull
    private Long nodeId;

    /**
     * 流程状态
     */
    @NotNull
    private ProcessStatusEnum processStatus;

    /**
     * 描述
     */
    private String description;

    /**
     * 节点确认信息[Json]
     */
    private String confirmInfo;

    /**
     * 用户审批来源
     */
    private String applyKey;


    /**
     * 处理人
     */
    private Long loginId;

    public ApplyProcessNodeDTO(Long nodeId, Long loginId) {
        this.nodeId = nodeId;
        this.loginId = loginId;
        this.processStatus = ProcessStatusEnum.COMPLETED;
    }

    public static ApplyProcessNodeDTO complete(Long nodeId, Long loginId) {
        return new ApplyProcessNodeDTO(nodeId, loginId);
    }
}
