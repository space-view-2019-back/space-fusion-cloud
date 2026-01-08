package com.ht.cloud.model.dto.plan;

import com.sf.core.model.vo.process.SfProcessNodeVo;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;


@Data
public class DeletePlanDto {

    /**
     * 数据ID
     */
    @NotNull
    private Long dataId;

    /**
     * 审批信息
     */
    private List<SfProcessNodeVo> nodeVos;
}
