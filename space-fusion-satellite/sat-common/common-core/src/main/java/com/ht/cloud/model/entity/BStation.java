package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;
import java.util.Set;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2021-03-26
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BStation implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 地面站名称
     */
    private String name;

    /**
     * 地面站英文名称
     */
    private String enName;

    /**
     * 地面站运营商ID
     */
    private Long providerId;

    /**
     * cesium上标注地面站label颜色，值为颜色英文，例如white/yellow
     */
    private String labelColor;

    /**
     * cesium上标注的地面站point颜色，值为颜色hex，例如#2C547E
     */
    private String pointColor;

    /**
     * 地面站经度
     */
    private Double longitude;

    /**
     * 地面站纬度
     */
    private Double latitude;

    /**
     * 地面站高程
     */
    private Double altitude;

    /**
     * 天线口径（m）
     */
    private Double antennaAperture;

    /**
     * 负责人
     */
    private String manager;

    /**
     * 负责人联系方式
     */
    private String managerMobile;

    /**
     * 站点是否启用(t-启用 f-禁用)
     */
    private Boolean status;

    /**
     * 地面站描述
     */
    private String description;

    /**
     * 地面站位标识
     */
    private String bitMark;

    /**
     * 是否有卫星过境
     */
    private Boolean isPassing;

    /**
     * 是否随路站点
     */
    private boolean aos;

    /**
     * 当前地面站仰角
     */
    @TableField(exist = false)
    private Double currentElevation;

    /*========================以下为自定义参数========================*/
    /**
     * 是否需要站点详情
     */
    @TableField(exist = false)
    private Boolean needStationDetails;

    /**
     * 站点详情信息
     */
    @TableField(exist = false)
    private List<RStationDetail> stationDetails;

    /**
     * 站点详情信息
     */
    @TableField(exist = false)
    private BProvider provider;

    /**
     * 可见性分析时所用最低仰角
     */
    @TableField(exist = false)
    private Double minElevation;

    /**
     * 站点拥有的频段
     */
    @TableField(exist = false)
    private Set<String> frequencyChannels;

    /**
     * 站点包含的所有功能
     */
    @TableField(exist = false)
    private Set<String> functions;

    /**
     * 功能信息
     */
    @TableField(exist = false)
    private String functionInfo;

    /**
     * 可见性分析时所用最高仰角
     */
    @TableField(exist = false)
    private Double maxElevation;

    /**
     * 任务规划时地面站执行的任务类型
     * - 数传
     * - 测控
     */
    @TableField(exist = false)
    private String taskType;

    /**
     * 链路状态
     */
    @TableField(exist = false)
    private Boolean connectionStatus;

    /**
     * 链路状态
     */
    @TableField(exist = false)
    private Boolean linkStatus;
    /**
     * 供应商名字
     */
    @TableField(exist = false)
    private String providerName;

    @TableField(exist = false)
    private List<Long> providerIdList;


    public BStation(Long id, String name, Long providerId, String labelColor, String pointColor, Double longitude, Double latitude, Double altitude, Double antennaAperture, String manager, String managerMobile, String description, String bitMark) {
        this.id = id;
        this.name = name;
        this.providerId = providerId;
        this.labelColor = labelColor;
        this.pointColor = pointColor;
        this.longitude = longitude;
        this.latitude = latitude;
        this.altitude = altitude;
        this.antennaAperture = antennaAperture;
        this.manager = manager;
        this.managerMobile = managerMobile;
        this.description = description;
        this.bitMark = bitMark;
    }
}
