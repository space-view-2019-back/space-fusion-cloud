package com.sf.schedule.model.dto.process;

import com.sf.core.model.enums.SfProcessStatusEnum;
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
    private SfProcessStatusEnum processStatus;

    /**
     * 描述
     */
    private String description;

    /**
     * 处理人
     */
    private Long loginId;

    public ApplyProcessNodeDTO(Long nodeId, Long loginId) {
        this.nodeId = nodeId;
        this.loginId = loginId;
        this.processStatus = SfProcessStatusEnum.COMPLETED;
    }

    public static ApplyProcessNodeDTO complete(Long nodeId, Long loginId) {
        return new ApplyProcessNodeDTO(nodeId, loginId);
    }
}
