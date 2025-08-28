package com.ht.cloud.model.bo.intg;

import com.ht.cloud.model.enums.SyncTypeEnum;
import lombok.Data;

import java.util.List;

@Data
public class SyncSatelliteBo {
    /**
     * 卫星英文名（双方保持一致）
     */
    private String satelliteName;

    /**
     * 需要同步的遥测包
     */
    private List<SyncPackageBo> packageList;

    /**
     * 是否需要同步星下遥测包
     */
    private SyncTypeEnum syncType;


}
