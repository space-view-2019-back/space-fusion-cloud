package com.ht.cloud.model.dto.kpi;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QueryKpiUserKpiAllReportDTO extends Page<Object> {
    /**
     * 姓名
     */
    private String nickname;

    /**
     * 部门idList
     */
    private List<Long> deptIdList;

    /**
     * 用户idList（前端不需要传）
     */
    private List<Long> userIdList;

    /**
     * 考核时间开始
     */
    private LocalDate examDateStart;

    /**
     * 考核时间结束
     */
    private LocalDate examDateEnd;

    /**
     * 评估时间开始
     */
    private LocalDate commentDateStart;

    /**
     * 评估时间结束
     */
    private LocalDate commentDateEnd;
}
