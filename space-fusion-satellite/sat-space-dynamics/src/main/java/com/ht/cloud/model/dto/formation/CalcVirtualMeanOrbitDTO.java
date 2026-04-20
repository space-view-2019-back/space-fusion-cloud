package com.ht.cloud.model.dto.formation;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;
import java.util.List;


@EqualsAndHashCode(callSuper = true)
@Data
public class CalcVirtualMeanOrbitDTO extends QuerySatelliteDTO {

    /**
     * 虚拟GNSS 数据
     */
    private List<SatelliteGnssData> gnssDataList;

    public CalcVirtualMeanOrbitDTO(List<SatelliteGnssData> gnssDataList, Long satelliteId) {
        this.gnssDataList = gnssDataList;
        this.satelliteId = satelliteId;
    }
}
