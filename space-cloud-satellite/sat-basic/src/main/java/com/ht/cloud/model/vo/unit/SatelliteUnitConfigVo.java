package com.ht.cloud.model.vo.unit;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SatelliteUnitConfigVo {

    private List<String> providerList;

    private List<String> unitGroupList;
}
