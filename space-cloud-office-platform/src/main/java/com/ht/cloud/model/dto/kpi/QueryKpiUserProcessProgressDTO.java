package com.ht.cloud.model.dto.kpi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.constraints.NotNull;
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
public class QueryKpiUserProcessProgressDTO extends Page<Object> {

    /**
     * 计划id
     */
    @NotNull(message = "计划ID不能为空")
    private Long kpiPlanId;

    /**
     * 姓名
     */
    private String nickname;

    /**
     * 职位
     */
    private String position;

    /**
     * 部门
     */
    private String department;
}
