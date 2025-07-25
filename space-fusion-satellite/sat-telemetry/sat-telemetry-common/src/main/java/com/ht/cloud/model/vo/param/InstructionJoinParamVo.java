package com.ht.cloud.model.vo.param;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BParamData;
import com.ht.cloud.model.entity.STelemetryPlanInstructionLog;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class InstructionJoinParamVo {

    /**
     * 指令ID
     */
    @JsonIgnore
    private Long insId;

    /**
     * 指令名称
     */
    private String insInfo;


    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 圈次代号
     */
    private String telemetryCode;

    /**
     * 星上时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Timestamp satelliteTime;

    /**
     * 指令上注详情
     */
    private List<STelemetryPlanInstructionLog> sendLogList;

    /**
     * 参数日志
     */
    private Map<Long, BParamData> paraDataGroup = new HashMap<>();

    /**
     * 参数详情（前）
     */
    private List<InstructionJoinParamVo> beforeDataList = new ArrayList<>();

    /**
     * 参数详情（后）
     */
    private List<InstructionJoinParamVo> afterDataList = new ArrayList<>();


    @JsonIgnore
    private Map<Timestamp, InstructionJoinParamVo> joinParamVoMap;


    public InstructionJoinParamVo(Timestamp satelliteTime) {
        this.satelliteTime = satelliteTime;
    }

    public InstructionJoinParamVo(Long satelliteId) {
        this.satelliteId = satelliteId;
    }

    public void appendData(BParamData paramData) {
        paraDataGroup.put(paramData.getParamId(), paramData);
    }

    public void appendFixData(long diffTime, BParamData paramData) {
        InstructionJoinParamVo fixVo = joinParamVoMap.get(paramData.getSatelliteTime());
        if (ObjectUtil.isNull(fixVo)) {
            fixVo = InstructionJoinParamVo.makeFixVo(paramData);
            joinParamVoMap.put(paramData.getSatelliteTime(), fixVo);
            if (diffTime > 0) {
                afterDataList.add(fixVo);
            } else {
                beforeDataList.add(fixVo);
            }
        }
        fixVo.appendData(paramData);
    }

    public static InstructionJoinParamVo makeFixVo(BParamData paramData) {
        InstructionJoinParamVo vo = new InstructionJoinParamVo(paramData.getSatelliteId());
        vo.setSatelliteTime(paramData.getSatelliteTime());
        vo.appendData(paramData);
        return vo;
    }
}
