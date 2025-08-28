package com.ht.cloud.model.bo.intg;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.enums.ProcIdTypeEnum;
import com.ht.cloud.model.enums.TelemetryCategoryTypeEnum;
import lombok.Data;

@Data
public class SyncParamBo {

    /**
     * 包代号
     */
    private String pkC;

    /**
     * 参数代号
     */
    private String pC;

    /**
     * 参数名
     */
    private String pN;

    /**
     * 字节长度
     */
    private Integer pL;

    /**
     * 字节偏移量
     */
    private Integer pO;

    /**
     * 掩码
     */
    private String pM;

    /**
     * 处理描述
     */
    private String pD;

    /**
     * 处理方法（放在procDesc之后等待其先初始化）
     */
    private ProcIdTypeEnum pI;


    /**
     * 单位
     */
    private String pU;

    /**
     * 最小值
     */
    private Double mnV;

    /**
     * 最大值
     */
    private Double mxV;

    /**
     * 处理详情
     */
    private String hl;

    /*绑定初始化用，避免再次查库*/
    private BParam entity;

    public BParam transEntity(Long paramId, Long satelliteId, Long pkgId) {
        BParam entity = new BParam();
        entity.setId(paramId);
        if (ObjectUtil.isNull(entity.getId())) {
            entity.setId(IdUtil.getSnowflakeNextId());
        }
        entity.setSatelliteId(satelliteId);
        entity.setParaCode(getPC());
        entity.setParaName(getPN());
        entity.setParaLen(getPL());
        entity.setParaOffset(getPO());
        entity.setParaUnit(getPU());
        entity.setParaMask(getPM());
        entity.setProcDesc(getPD());
        entity.setMinValue(getMnV());
        entity.setMaxValue(getMxV());
        entity.setPkgId(pkgId);
        entity.setProcId(getPI());
        entity.setCategoryType(TelemetryCategoryTypeEnum.TELEMETRY);
        entity.setIsCompareWithPrevious(Boolean.TRUE);
        setEntity(entity);
        return entity;
    }
}
