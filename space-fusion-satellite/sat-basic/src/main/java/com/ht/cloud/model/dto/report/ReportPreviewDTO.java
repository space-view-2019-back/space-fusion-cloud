package com.ht.cloud.model.dto.report;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class ReportPreviewDTO {

    @NotNull(message = "报表ID不能为空")
    private Long reportId;

}