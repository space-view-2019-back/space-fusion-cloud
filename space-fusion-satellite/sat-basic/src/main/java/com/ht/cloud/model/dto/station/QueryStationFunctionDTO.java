package com.ht.cloud.model.dto.station;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@Schema(description = "地面站功能查询请求参数")
public class QueryStationFunctionDTO {

    /**
     * 卫星ID
     */
    @Schema(description = "卫星ID集合")
    protected List<Long> satelliteIds;

    /**
     * 功能名称
     */
    @Schema(description = "功能名称")
    private String functions;

    public QueryStationFunctionDTO(List<Long> satelliteIds) {
        this.satelliteIds = satelliteIds;
    }
}
