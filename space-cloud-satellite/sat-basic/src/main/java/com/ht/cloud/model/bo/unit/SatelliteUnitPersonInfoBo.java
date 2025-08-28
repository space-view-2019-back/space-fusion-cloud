package com.ht.cloud.model.bo.unit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SatelliteUnitPersonInfoBo implements Serializable {


    private Long satId;

    private Long userId;

}
