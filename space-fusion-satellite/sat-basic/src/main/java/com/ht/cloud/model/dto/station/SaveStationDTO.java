package com.ht.cloud.model.dto.station;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.entity.BStation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class SaveStationDTO {

    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 地面站名称
     */
    @NotBlank
    private String name;


    /**
     * 地面站运营商ID
     */
    @NotNull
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
    @NotNull
    private Double longitude;

    /**
     * 地面站纬度
     */
    @NotNull
    private Double latitude;

    /**
     * 地面站高程
     */
    @NotNull
    private Double altitude;

    /**
     * 天线口径（m）
     */
    @NotNull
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
     * 地面站描述
     */
    private String description;

    /**
     * 地面站位标识
     */
    @NotBlank
    private String bitMark;

    /**
     * 是否随路站点
     */
    private boolean aos;

    @NotEmpty
    private List<SaveStationDetailDTO> stationDetails;

    public BStation transEty() {
        BStation bStation = new BStation(id, name, providerId, labelColor, pointColor, longitude, latitude, altitude, antennaAperture, manager, managerMobile, description, bitMark);
    bStation.setAos(aos);
    return bStation;
    }

}
