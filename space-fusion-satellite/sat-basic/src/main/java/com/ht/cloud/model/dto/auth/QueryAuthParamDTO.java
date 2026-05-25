package com.ht.cloud.model.dto.auth;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.enums.algorithmCalc.QueryAuthParamSourceEnum;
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

    /**
     * 查询来源(默认可以不传，历史页面加个标记)
     */
    private QueryAuthParamSourceEnum querySource = QueryAuthParamSourceEnum.DEFAULT;

}
