package com.ht.cloud.model.bo.unitTotal;

import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.sf.core.utils.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuerySatelliteUnitGroup implements Serializable {


    /**
     * 部件型号
     */
    private String unitStyle;

    /**
     * 厂家名称
     */
    private String providerName;

    private Long satelliteId;

    private String satelliteIdStr;

    public QuerySatelliteUnitGroup(String groupInfo, String satelliteId) {
        String[] groupInfos = groupInfo.split(StrUtil.AT);
        this.unitStyle = groupInfos[0];
        this.providerName = groupInfos[1];
        this.satelliteId = Long.parseLong(satelliteId);
        this.satelliteIdStr = String.format(SatSystemGlobalConstant.SQL_LIKE_ONE, satelliteId);
    }


    public String providerStyle() {
        return unitStyle + "@" + providerName;
    }
}
