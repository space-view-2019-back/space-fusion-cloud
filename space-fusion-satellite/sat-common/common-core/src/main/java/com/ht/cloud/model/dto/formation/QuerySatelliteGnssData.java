package com.ht.cloud.model.dto.formation;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
public class QuerySatelliteGnssData {
    /**
     * 卫星ID
     */
    private Long satelliteId;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

    /**
     * 查询配置
     */
    private OrbitalFormationParamCfg formationParamCfg ;

    /**
     * 是否要最后一条
     */
    private boolean last;

    public QuerySatelliteGnssData(Long satelliteId,OrbitalFormationParamCfg formationParamCfg) {
        this.satelliteId = satelliteId;

        this.formationParamCfg = formationParamCfg;
    }

    public void putQueryTime(LocalDateTime startTime, LocalDateTime endTime, boolean last){
        this.startTime = startTime;
        this.endTime = endTime;
        this.last = last;
    }
}
