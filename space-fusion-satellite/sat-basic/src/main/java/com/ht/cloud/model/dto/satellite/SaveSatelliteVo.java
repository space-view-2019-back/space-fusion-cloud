package com.ht.cloud.model.dto.satellite;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.bo.satellite.SatelliteExpInfo;
import com.ht.cloud.model.enums.SatelliteTaskStageEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class SaveSatelliteVo {

    /**
     * 主键-int8雪花算法
     */
    @NotNull
    private Long id;

    /**
     * 卫星名称（中文）
     */
    private String cnName;

    /**
     * 卫星名称（英文）
     */
    private String enName;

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
    private String expInfo;

    private String description;

    /**
     * 卫星寿命(年)
     */
    private Integer lifeYear;


    /**
     * 主任设计师
     */
    @NotEmpty
    private List<Long> chiefDesignerList;

    private String chiefDesigner;

    /**
     * 运管负责人
     */
    private Long operationsManager;

    @NotNull
    private SatelliteExpInfo satelliteExpInfo;

    /**
     * 任务阶段
     */
    @NotNull
    private SatelliteTaskStageEnum taskStage;

    /**
     * 离轨时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime  deorbitedTime;


    private List<Long> stationIdList;

    public void transExp() {
        this.expInfo = JacksonUtil.toJsonString(satelliteExpInfo);
    }

}
