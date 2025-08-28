package com.ht.cloud.model.bo.intg;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.enums.TelemetryCategoryTypeEnum;
import lombok.Data;

import java.util.List;

@Data
public class SyncPackageBo {

    /**
     * 星上包代号
     */
    private String pkgFlag;

    /**
     * 包长
     */
    private Integer pkgLen;

    /**
     * 包描述
     */
    private String pkgDesc;

    /**
     * 更新周期(毫秒)
     */
    private Integer updateTime;

    /**
     * 程序所用包代号
     */
    private String pkgCode;
    /**
     * 子包标识
     */
    private String subFlag;

    /**
     * 需要同步的遥测参
     */
    private List<SyncParamBo> paramList;

    public BPackage transEntity(Long packageId, Long satelliteId) {
        BPackage entity = new BPackage();
        entity.setId(packageId);
        if (ObjectUtil.isNull(entity.getId())) {
            entity.setId(IdUtil.getSnowflakeNextId());
        }
        entity.setCategoryType(TelemetryCategoryTypeEnum.TELEMETRY);
        entity.setPkgLen(getPkgLen());
        entity.setUpdateTime(getUpdateTime());
        entity.setPkgFlag(getPkgFlag());
        entity.setPkgCode(getPkgCode());
        entity.setPkgDesc(getPkgDesc());
        entity.setSatelliteId(satelliteId);
        entity.setSubFlag(subFlag);
        return entity;
    }

}
