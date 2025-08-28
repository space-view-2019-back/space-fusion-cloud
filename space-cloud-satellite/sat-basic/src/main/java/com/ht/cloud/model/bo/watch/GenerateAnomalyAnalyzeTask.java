package com.ht.cloud.model.bo.watch;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BAnomalyAnalyzeTask;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class GenerateAnomalyAnalyzeTask {
    /**
     * 卫星ID
     */
    @NotNull
    private Long satelliteId;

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



    public BAnomalyAnalyzeTask makeEty(Long loginId){
        return new BAnomalyAnalyzeTask(satelliteId,startTime,endTime,loginId);
    }

}
