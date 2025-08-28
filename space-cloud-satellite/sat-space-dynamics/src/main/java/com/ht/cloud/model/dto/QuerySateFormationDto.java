package com.ht.cloud.model.dto;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.vo.SateFormationVo;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
public class QuerySateFormationDto {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @NotNull
    private LocalDateTime satelliteTime;

    public QuerySateFormationDto(LocalDateTime satelliteTime) {
        this.satelliteTime = satelliteTime;
    }

    ;

    public SateFormationVo transVo() {
        return new SateFormationVo(satelliteTime);
    }
}
