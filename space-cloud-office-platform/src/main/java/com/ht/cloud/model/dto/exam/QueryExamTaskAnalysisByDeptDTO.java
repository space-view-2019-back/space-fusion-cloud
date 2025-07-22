package com.ht.cloud.model.dto.exam;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 用户考试DTO
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Data
@NoArgsConstructor
public class QueryExamTaskAnalysisByDeptDTO {

    /**
     * 考试ID
     */
    private Long examTaskId;

    /**
     * 部门ID List
     */
    private List<Long> deptIdList;
}
