package com.sf.basic.model.dto.sys;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.basic.model.entity.BSystem;
import com.sf.basic.model.enums.ResourceRelateTypeEnum;
import com.sf.core.model.enums.BooleanFlagEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class MaintenanceSystemDTO {

    /**
     * id
     */
    @NotNull
    private Long id;

    /**
     *  维护结束时间
     */
    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;



}
