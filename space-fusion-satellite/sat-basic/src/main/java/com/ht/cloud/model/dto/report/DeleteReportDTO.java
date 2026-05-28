package com.ht.cloud.model.dto.report;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class DeleteReportDTO {

    @NotEmpty(message = "报表ID集合不能为空")
    private List<Long> reportIds;

}