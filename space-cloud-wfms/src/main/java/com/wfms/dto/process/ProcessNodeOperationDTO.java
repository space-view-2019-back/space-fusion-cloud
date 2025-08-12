package com.wfms.dto.process;

import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.wfms.enums.ProcessNodeStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ProcessNodeOperationDTO {


    /**
     * 主键-int8雪花算法
     */
    @NotNull(message = "节点ID")
    private Long nodeId;

    /**
     * 主键-int8雪花算法
     */
    @NotNull(message = "节点状态")
    private ProcessNodeStatusEnum nodeStatus;

    List<SfProcessNodeVo> nodeVos;

    private String description;
}
