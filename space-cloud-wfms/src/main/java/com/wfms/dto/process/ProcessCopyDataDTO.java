package com.wfms.dto.process;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class ProcessCopyDataDTO {


    @NotNull(message = "原流程ID")
    private Long sourceId;

    /**
     * 型号
     */
    @NotNull(message = "型号")
    private Long styleId;

    /**
     * 专业组
     */
    @NotBlank(message = "专业组")
    private String techGroup;

    /**
     * 流程名称
     */
    @NotBlank(message = "流程名称")
    private String name;

    /**
     * 开始时间
     */
    @NotNull(message = "开始时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @NotNull(message = "结束时间")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

    /**
     * 默认审核人
     */
    @NotNull(message = "默认审核人")
    private Long defApplyUserId;

    /**
     * 图例描述1
     */
    private String starDesc;

    /**
     * 图例描述2
     */
    private String squareDesc;

    /**
     * 图例描述3
     */
    private String triangleDesc;

    /**
     * 关联复制
     */
    boolean refCopy;

}
