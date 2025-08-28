package com.ht.cloud.model.dto.process;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BProcess;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.*;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryProcessCenterDTO extends Page<BProcess> {


    /**
     * 系统ID
     */
    private Long systemId;

    /**
     * 模板ID
     */
    private Long templateId;

    /**
     * 类型
     * 1 待我审批的流程
     * 2 我已经审批过的流程
     * 3 我发起的流程
     * 4 我收到的流程
     */
    @Max(4)
    @Min(1)
    private int type = 1;

    private Long loginId;
}
