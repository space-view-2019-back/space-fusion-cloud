package com.ht.cloud.model.bo;

import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.enums.WebSocketPushTypeEnum;
import com.sf.core.utils.StrUtil;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;


@Data
@NoArgsConstructor
public class TempSatelliteFrameData  {
    /**
     * 卫星ID
     */

    @NotNull
    private Long satelliteId;


    @NotBlank
    private String frameData;

    public TempSatelliteFrameData(Long satelliteId, String frameData) {
        this.satelliteId = satelliteId;
        this.frameData = frameData;
    }

    public static TempSatelliteFrameData make (Long satelliteId, String frameData) {
        return new TempSatelliteFrameData(satelliteId, frameData);
    }
}
