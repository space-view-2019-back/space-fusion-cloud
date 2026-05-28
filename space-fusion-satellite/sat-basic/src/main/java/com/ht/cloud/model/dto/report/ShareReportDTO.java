package com.ht.cloud.model.dto.report;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class ShareReportDTO {

    @NotEmpty(message = "报表ID集合不能为空")
    private List<Long> reportIds;

    @NotEmpty(message = "用户ID集合不能为空")
    private List<Long> userIds;

    private Long loginId ;
}