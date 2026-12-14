package com.ht.cloud.model.vo.zte;


import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class ZteGnssQueryVo {

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.UTC_PATTERN, timezone = "GMT+8")
    @NotNull
    private LocalDateTime start;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.UTC_PATTERN, timezone = "GMT+8")
    @NotNull
    private LocalDateTime end;

    @NotEmpty
    private String paramCodes;

    public void transToUtc8(){
        this.start = start.plusHours(8);
        this.end = end.plusHours(8);
    }

}
