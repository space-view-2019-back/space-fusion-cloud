package com.ht.cloud.model.dto;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.vo.SateFormationVo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Schema(description = "查询卫星编队请求参数")
@Data
@NoArgsConstructor
public class QuerySateFormationDto {

    @Schema(description = "卫星时间", required = true, example = "2024-01-01 12:00:00")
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
