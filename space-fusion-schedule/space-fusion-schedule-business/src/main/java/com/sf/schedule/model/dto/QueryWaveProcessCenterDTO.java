package com.sf.schedule.model.dto;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryWaveProcessCenterDTO extends Page<Object> {


    /**
     * 系统ID
     */
    private Long systemId;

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
