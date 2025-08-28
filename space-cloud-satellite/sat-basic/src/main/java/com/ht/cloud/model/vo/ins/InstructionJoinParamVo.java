package com.ht.cloud.model.vo.ins;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BParamData;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
public class InstructionJoinParamVo {

    /**
     * 指令代号
     */
    private String insCode;

    /**
     * 指令描述
     */
    private String insDesc;


    private Long insId;

    /**
     * 星上时间
     */
    @JsonIgnore
    private String satelliteTimeFmt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_MS_PATTERN)
    private LocalDateTime satelliteTime;

    @JsonIgnore
    private LocalDateTime insertTime;

    /**
     * 发送描述
     */
    private String sendDesc;

    private List<String> sendDescList;

    private Map<Long, BParamData> paraDataGroup;

    public static InstructionJoinParamVo emptyVo(String satelliteTime) {
        InstructionJoinParamVo joinVo = new InstructionJoinParamVo();
        joinVo.setSatelliteTime(LocalDateTimeUtil.parse(satelliteTime, DatePattern.NORM_DATETIME_MS_PATTERN));
        joinVo.setSatelliteTimeFmt(satelliteTime);
        return joinVo;
    }

}
