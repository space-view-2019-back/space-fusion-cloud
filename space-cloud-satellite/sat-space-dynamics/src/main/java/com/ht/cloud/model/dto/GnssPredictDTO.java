package com.ht.cloud.model.dto;

import com.sf.core.utils.JacksonUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2024-04-11
 **/
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class GnssPredictDTO {

    private Long satelliteId;

    private Integer inputGnssDataMinutes;

    private LocalDateTime t0;

    private Integer predictMinutes;

    public static void main(String[] args) {
        GnssPredictDTO gnssPredictDTO = new GnssPredictDTO().setSatelliteId(19L).setInputGnssDataMinutes(180).setT0(LocalDateTime.now()).setPredictMinutes(10080);
        JacksonUtil.toJsonString(gnssPredictDTO);
    }
}
