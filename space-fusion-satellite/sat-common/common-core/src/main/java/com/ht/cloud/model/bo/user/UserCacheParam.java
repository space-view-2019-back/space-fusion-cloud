package com.ht.cloud.model.bo.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.enums.ProcIdTypeEnum;
import com.ht.cloud.model.enums.TelemetryCategoryTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2020-06-18
 */
@Data
@EqualsAndHashCode(callSuper = false)
public class UserCacheParam implements Serializable, Cloneable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 参数代号
     */
    private String paraCode;

    /**
     * 参数名
     */
    private String paraName;

    /**
     * b_satellite表id
     */
    @JsonIgnore
    private Long satelliteId;

    /**
     * 参数所属遥测包
     */
    private Long pkgId;

    /**
     * 是否为自定义
     */
    private Boolean customized;

    /**
     * 处理方法
     */
    private ProcIdTypeEnum procId;

    /**
     * 处理描述
     */
    private String procDesc;

    /**
     * 参考 BParam的type
     */
    private Integer type;

    public static UserCacheParam newCacheParam(BParam param) {
        UserCacheParam userCacheParam = new UserCacheParam();
        userCacheParam.setId(param.getId());
        userCacheParam.setParaCode(param.getParaCode());
        userCacheParam.setPkgId(param.getPkgId());
        userCacheParam.setProcId(param.getProcId());
        userCacheParam.setParaName(param.getParaName());
        userCacheParam.setProcDesc(param.getProcDesc());
        userCacheParam.setSatelliteId(param.getSatelliteId());
        userCacheParam.setCustomized(TelemetryCategoryTypeEnum.CUSTOM == param.getCategoryType());
        userCacheParam.setType(1);
        return userCacheParam;
    }

    public String getParaInfo() {
        return getParaCode() + "_" + getProcDesc();
    }


}
