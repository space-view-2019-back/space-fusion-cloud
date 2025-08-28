package com.ht.cloud.model.vo.param;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BParamData;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
public class ParamJoinParamVo {

    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 星上时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_MS_PATTERN)
    private Timestamp satelliteTime;

    /**
     * 入库时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_MS_PATTERN)
    private Timestamp insertTime;

    /**
     * 参数详情
     */
    private Map<Long, BParamData> paraDataGroup;


    /**
     * 参数详情（前）
     */
    private List<ParamJoinParamVo> beforeDataList = new ArrayList<>();

    /**
     * 参数详情（后）
     */
    private List<ParamJoinParamVo> afterDataList = new ArrayList<>();


    @JsonIgnore
    private Map<Timestamp, ParamJoinParamVo> joinParamVoMap;

    public ParamJoinParamVo(Long satelliteId) {
        this.satelliteId = satelliteId;
        this.paraDataGroup = new HashMap<>();
    }

    public ParamJoinParamVo(Long satelliteId, BParamData paramData) {

        this.satelliteId = satelliteId;
        this.satelliteTime = paramData.getSatelliteTime();
        this.insertTime = paramData.getInsertTime();

        this.paraDataGroup = new HashMap<>();
        this.joinParamVoMap = new HashMap<>();
        appendData(paramData);
    }

    public void appendData(BParamData paramData) {
        paraDataGroup.put(paramData.getParamId(), paramData);
    }

    public void appendFixData(long diffTime, BParamData paramData) {
        ParamJoinParamVo fixVo = joinParamVoMap.get(paramData.getSatelliteTime());
        if (ObjectUtil.isNull(fixVo)) {
            fixVo = ParamJoinParamVo.makeFixVo(paramData);
            joinParamVoMap.put(paramData.getSatelliteTime(), fixVo);
            if (diffTime > 0) {
                afterDataList.add(fixVo);
            } else {
                beforeDataList.add(fixVo);
            }
        }
        fixVo.appendData(paramData);
    }

    public static ParamJoinParamVo makeVo(Long satelliteId, BParamData paramData) {
        return new ParamJoinParamVo(satelliteId, paramData);
    }


    public static ParamJoinParamVo makeFixVo(BParamData paramData) {
        ParamJoinParamVo vo = new ParamJoinParamVo(paramData.getSatelliteId());
        vo.setSatelliteTime(paramData.getSatelliteTime());
        vo.appendData(paramData);
        return vo;
    }

}
