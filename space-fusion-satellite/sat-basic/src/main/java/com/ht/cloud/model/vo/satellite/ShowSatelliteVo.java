package com.ht.cloud.model.vo.satellite;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.dto.satellite.FactoryParameters;
import com.ht.cloud.model.dto.satellite.InOrbit;
import com.ht.cloud.model.dto.satellite.OrbitControl;
import com.ht.cloud.model.dto.satellite.SatelliteExpInfo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class ShowSatelliteVo {

    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 卫星名称（中文）
     */
    private String cnName;

    private String avatar;

    /**
     * 是否启用(t-启动 f-禁用)
     */
    private Boolean status;

    /**
     * 卫星名称（英文）
     */
    private String enName;

    private String description;

    /**
     * 美国航天部队分配给卫星的目录号
     */
    private String catalogNumber;



    /**
     * 地面站分配给卫星的目录号
     */
    private String stationCatalogNumber;

    /**
     * 轨道倾角
     */
    private String orbitDip;

    /**
     * 轨道高度
     */
    private String orbitHeight;

    /**
     * 发射时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime launchTime;

    /**
     * 额外信息
     */
    @JsonIgnore
    private String expInfo;

    /**
     * 卫星寿命(年)
     */
    private Integer lifeYear;


    /**
     * 卫星所属星座ID,对应b_constellation表
     */
    private Long constellationId;

    /**
     * 卫星识别码
     */
    private String signCode;

    /**
     * 排序 越小越在前
     */
    private Integer sort;

    /**
     * 主任设计师
     */
    @JsonIgnore
    private String chiefDesigner;

    /**
     * 主任设计师
     */
    private List<Long> chiefDesignerList;

    /**
     * 运管负责人
     */
    private Long operationsManager;


    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;

    /**
     * 站点数目
     */
    private Integer stationCount = 0;

    /**
     * 机器人数目
     */
    private Integer robotCount = 0;

    private List<Long> stationIdList;

    private SatelliteExpInfo satelliteExpInfo;

    public void transExp() {
        if (StrUtil.isNotEmpty(expInfo)) {
            satelliteExpInfo = JacksonUtil.parseObject(expInfo, SatelliteExpInfo.class);
        } else {
            satelliteExpInfo = new SatelliteExpInfo(new OrbitControl(), new InOrbit(), new FactoryParameters());
        }
    }
}
