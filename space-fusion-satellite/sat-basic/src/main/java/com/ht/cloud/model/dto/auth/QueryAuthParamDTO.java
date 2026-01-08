package com.ht.cloud.model.dto.auth;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class QueryAuthParamDTO extends QuerySatelliteDTO {

    /**
     * 显示包
     */
    private boolean onlyPackage;


    /**
     * 显示描述
     */
    private boolean showDesc;

}
