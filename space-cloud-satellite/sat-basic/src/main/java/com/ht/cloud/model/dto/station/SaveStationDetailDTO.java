package com.ht.cloud.model.dto.station;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.RStationDetail;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2021-03-26
 */
@Data
public class SaveStationDetailDTO {

    private static final long serialVersionUID = 1L;

    /**
     * 仰角范围-最低仰角
     */
    @NotNull
    private Double minElevation;

    /**
     * 仰角范围-最高仰角
     */
    @NotNull
    private Double maxElevation;

    /**
     * 频段(各频段之间以'|'分隔)
     */
    @NotBlank
    private String frequencyChannel;

    /**
     * 地面站功能(各功能之间以'|'分隔)
     */
    @NotBlank
    private String function;

    /**
     * G/T(db/k)
     */
    @NotNull
    private Double gPerT;

    /**
     * EIRP(dbw)
     */
    @NotNull
    private Double eirp;

    /**
     * 接收灵敏度(dbm)
     */
    @NotNull
    private Double receiverSensitivity;

    /**
     * 天线增益(dbi)
     */
    @NotNull
    private Double antennaGain;

    public RStationDetail transEty(Long stationId) {
        return new RStationDetail(stationId, minElevation, maxElevation, frequencyChannel, function, gPerT, eirp, receiverSensitivity, antennaGain);
    }
}
