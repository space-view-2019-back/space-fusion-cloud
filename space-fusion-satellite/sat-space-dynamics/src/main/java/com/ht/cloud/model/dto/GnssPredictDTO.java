package com.ht.cloud.model.dto;

import com.sf.core.utils.JacksonUtil;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "GNSS预测请求参数")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Accessors(chain = true)
public class GnssPredictDTO {

    @Schema(description = "卫星ID", example = "1")
    private Long satelliteId;

    @Schema(description = "输入的GNSS数据时长（分钟）", example = "180")
    private Integer inputGnssDataMinutes;

    @Schema(description = "预测起始时间", example = "2024-01-01 12:00:00")
    private LocalDateTime t0;

    @Schema(description = "预测时长（分钟）", example = "10080")
    private Integer predictMinutes;

    public static void main(String[] args) {
        GnssPredictDTO gnssPredictDTO = new GnssPredictDTO().setSatelliteId(19L).setInputGnssDataMinutes(180).setT0(LocalDateTime.now()).setPredictMinutes(10080);
        JacksonUtil.toJsonString(gnssPredictDTO);
    }
}
