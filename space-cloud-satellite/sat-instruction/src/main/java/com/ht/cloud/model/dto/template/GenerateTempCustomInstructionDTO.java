package com.ht.cloud.model.dto.template;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BInstructionTemplate;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@EqualsAndHashCode(callSuper = true)
public class GenerateTempCustomInstructionDTO extends QuerySatelliteDTO {

    /**
     * 指令模板对象（与指令模板id二选一）
     */
    @NotNull
    private BInstructionTemplate instructionTemplate;

    /**
     * 开始时间
     */
    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

    /**
     * 用户输入/选择项
     */
    private Map<Long, String> idSelectedOptionMap;

    /**
     * 申请ID
     */
    private Long applicationId;
}
