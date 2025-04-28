package com.ht.cloud.model.dto.meeting;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 领导来访DTO
 */
@Data
@NoArgsConstructor
public class MeetingReceptionDTO {


    /**
     * 接待单位
     */
    @NotBlank(message = "接待单位不能为空")
    private String hostUnit;

    /**
     * 接待人员
     */
    @NotBlank(message = "接待人员不能为空")
    private String receptionPerson;

    /**
     * 来访事由
     */
    @NotBlank(message = "来访事由不能为空")
    private String visitReason;

    /**
     * 来访单位
     */
    @NotBlank(message = "来访单位不能为空")
    private String visitorUnit;

    /**
     * 来访人员
     */
    @NotBlank(message = "来访人员不能为空")
    private String visitorName;

    /**
     * 来访时间
     */
    @NotNull(message = "来访时间不能为空")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime visitTime;

    /**
     * 接待地点
     */
    @NotBlank(message = "接待地点不能为空")
    private String receptionLocation;

}
