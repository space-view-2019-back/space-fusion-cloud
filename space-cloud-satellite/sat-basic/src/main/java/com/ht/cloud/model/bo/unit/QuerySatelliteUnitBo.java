package com.ht.cloud.model.bo.unit;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.entity.BSatelliteUnit;
import lombok.*;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class QuerySatelliteUnitBo extends Page<BSatelliteUnit> {

    private String satelliteId;

    /**
     * 分系统
     */
    private String sysCode;

    /**
     * 部件统称
     */
    private String unitGroup;

    /**
     * 部件型号
     */
    private String unitStyle;

    /**
     * 厂家名称
     */
    private String providerName;


}
