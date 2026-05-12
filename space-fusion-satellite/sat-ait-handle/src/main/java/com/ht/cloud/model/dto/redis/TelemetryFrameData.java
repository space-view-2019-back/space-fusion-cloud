package com.ht.cloud.model.dto.redis;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.vo.redis.AitFrameDataVO;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TelemetryFrameData {
    private Long starCode;
    private String tmFrameData;
    private Integer crcResult;
    private String testLevel;
    private String devResourceCode;
    private String devChannelCode;
    private String dataSource;
    private Integer starTime;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_MS_PATTERN)
    private LocalDateTime gatherTime;

    private Integer dataType;
    private Integer dataTag;
    private Integer dataSaveFlag;
    private Long frameGuid;
    private String protocol;

    public AitFrameDataVO makeVo(){
        AitFrameDataVO aitFrameVO = new AitFrameDataVO(starCode,crcResult,testLevel,gatherTime);
        aitFrameVO.setTmFrameData( StrUtil.split(tmFrameData,2));
        return aitFrameVO;
    }
}
