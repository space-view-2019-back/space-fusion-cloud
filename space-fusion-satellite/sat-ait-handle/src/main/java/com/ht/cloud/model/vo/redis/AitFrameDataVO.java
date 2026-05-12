package com.ht.cloud.model.vo.redis;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.util.ServiceUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AitFrameDataVO {

    /**
     * 卫星标识
     */
    private Long satelliteId;

    /**
     * 测试级别
     */
    private String testLevel;

    /**
     * 帧计数
     */
    private Integer frameIdx;

    /**
     * 帧计数异常
     */
    private boolean frameIdxError;

    /**
     * 采集时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime gatherTime;

    /**
     * 遥测数据
     */
    private String[] tmFrameData;


    /**
     * CRC计算结果  0 正常
     */
    private Integer crcResult;

    public AitFrameDataVO(Long satelliteId, Integer crcResult, String testLevel, LocalDateTime gatherTime) {
        this.satelliteId = satelliteId;
        this.crcResult = crcResult;
        this.testLevel = testLevel;
        this.gatherTime = gatherTime;
    }

    public void valid(AitFrameDataVO aitFrameVO) {
        if(ObjectUtil.isNotNull(aitFrameVO)) {
           int subIdx = frameIdx -  aitFrameVO.getFrameIdx();
           if(subIdx != 1) {
               frameIdxError = subIdx != -255 || frameIdx != 0 || aitFrameVO.getFrameIdx() != 255;
           }
        }
        ServiceUtil.instance.getSatelliteFrameMap().put(satelliteId,this);
    }
}
