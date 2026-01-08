package com.ht.cloud.model.dto.station;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class QueryStationFunctionDTO {

    /**
     * 卫星ID
     */
    protected List<Long> satelliteIds;

    /**
     * 功能名称
     */
    private String functions;

    public QueryStationFunctionDTO(List<Long> satelliteIds) {
        this.satelliteIds = satelliteIds;
    }
}
