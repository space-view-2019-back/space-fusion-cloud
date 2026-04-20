package com.ht.cloud.model.vo.param;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BParamData;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2023-08-15
 */
@Data
@NoArgsConstructor
public class PushParamDataVo {

    /**
     * b_param表id
     */
    private Long paramId;

    /**
     * 源码值
     */
    private String rawValue;

    /**
     * 工程值
     */
    private String paramValue;

    /**
     *
     */
    private Boolean error;

    /***********推送时再赋值************/
    /**
     * 星上时间，TS
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Timestamp satelliteTime;

    /**
     * 入库时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss.SSS")
    private Timestamp insertTime;


    /***********圈次异常是推送************/

    /**
     * 参数代号
     */
    private String paraCode;

    /**
     * 参数名
     */
    private String paraName;

    /**
     * 包ID
     */
    private Long packageId;

    public PushParamDataVo(BParamData paramData) {
        this.paramId = paramData.getParamId();
        this.rawValue = paramData.getRawValue();
        this.paramValue = paramData.getParamValueDetail();
        this.error = paramData.getError();
    }

    public static PushParamDataVo makeErrorVo(BParamData paramData) {
        PushParamDataVo pushParamDataVo = new PushParamDataVo(paramData);
        pushParamDataVo.setSatelliteTime(paramData.getSatelliteTime());
        pushParamDataVo.setInsertTime(paramData.getInsertTime());
        pushParamDataVo.setParaCode(paramData.getParaCode());
        pushParamDataVo.setParaName(paramData.getParaName());
        pushParamDataVo.setPackageId(paramData.getPackageId());
        return pushParamDataVo;
    }

    public static PushParamDataVo makeVoForPushMsg(BParamData paramData) {
        PushParamDataVo pushParamDataVo = new PushParamDataVo(paramData);
        pushParamDataVo.setSatelliteTime(paramData.getSatelliteTime());
        pushParamDataVo.setInsertTime(paramData.getInsertTime());
        pushParamDataVo.setParaCode(paramData.getParaCode());
        pushParamDataVo.setParaName(paramData.getParaName());
        pushParamDataVo.setPackageId(paramData.getPackageId());
        return pushParamDataVo;
    }

}
