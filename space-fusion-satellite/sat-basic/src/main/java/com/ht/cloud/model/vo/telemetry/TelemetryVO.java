package com.ht.cloud.model.vo.telemetry;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.core.model.vo.VueBigSelectVO;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class TelemetryVO {

    /**
     * 圈次ID
     */
    private Long id;

    /**
     * 圈次代码
     */
    private String code;

    /**
     * 地面站
     */
    private String stationName;

    /**
     * 计划开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime scheduledStartTime;

    /**
     * 计划结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime scheduledEndTime;

    /**
     * 指令列表
     */
    private List<VueBigSelectVO> instructionList;


}
