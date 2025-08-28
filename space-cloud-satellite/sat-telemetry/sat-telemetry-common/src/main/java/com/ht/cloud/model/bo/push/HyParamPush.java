package com.ht.cloud.model.bo.push;


import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HyParamPush {

    private String satelliteCode;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_MS_PATTERN, timezone = "GMT+8")
    private LocalDateTime satelliteTime;

    private Boolean isDelay;

    private List<HyParamPushDetail> paramList;

    public HyParamPush(String satelliteCode, LocalDateTime satelliteTime, Boolean isDelay) {
        this.satelliteCode = satelliteCode;
        this.satelliteTime = satelliteTime;
        this.isDelay = isDelay;
        this.paramList = new ArrayList<>();
    }
}
