package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.bo.unit.SatelliteUnitPersonInfoBo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2023-12-13
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("b_satellite_unit")
public class BSatelliteUnit implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 部件类型
     */
    private String unitType;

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

    /**
     * 所属设备
     */
    private String device;

    /**
     * 部件负责人存json
     */
    @JsonIgnore
    private String unitPersonInfo;


    /**
     * 创建人ID，对应s_user表ID
     */
    private Long createUserId;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新人id
     */
    private Long updateUserId;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;


    @TableField(exist = false)
    private List<SatelliteUnitPersonInfoBo> unitPersonList;

    public void init() {
        if (StrUtil.isNotBlank(unitPersonInfo)) {
            unitPersonList = JacksonUtil.jsonToList(unitPersonInfo, SatelliteUnitPersonInfoBo.class);
        }
    }

    public String providerStyle() {
        return unitStyle + "@" + providerName;
    }

    public String uniqueCode() {
        return unitStyle + "@" + providerName + "@" + device;
    }

    public BSatelliteUnit(Long id, String unitType, String sysCode, String unitGroup, String unitStyle, String providerName, List<SatelliteUnitPersonInfoBo> unitPersonList) {
        this.id = id;
        this.unitType = unitType;
        this.sysCode = sysCode;
        this.unitGroup = unitGroup;
        this.unitStyle = unitStyle;
        this.providerName = providerName;
        this.unitPersonInfo = JacksonUtil.toJsonString(unitPersonList);
    }
}
