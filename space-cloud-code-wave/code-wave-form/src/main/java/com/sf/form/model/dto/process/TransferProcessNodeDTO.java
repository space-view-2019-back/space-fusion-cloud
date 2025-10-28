package com.sf.form.model.dto.process;

import com.sf.core.model.enums.SfProcessStatusEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class TransferProcessNodeDTO {

    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    private Long nodeId;


    /**
     * 转交目标用户id
     */
    @NotNull(message = "转交目标用户id不能为空")
    private Long targetUserId;


    /**
     * 前端不传
     */
    private Long loginId;

}
