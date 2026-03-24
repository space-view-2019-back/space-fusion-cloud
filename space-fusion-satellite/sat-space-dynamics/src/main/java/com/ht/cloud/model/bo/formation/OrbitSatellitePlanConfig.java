package com.ht.cloud.model.bo.formation;

import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 备选基准星表 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrbitSatellitePlanConfig {

    /**
     * 卫星ID
     */
    @NotEmpty
    private List<Long> satelliteIds;

}
