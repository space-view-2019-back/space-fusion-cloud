package com.ht.cloud.model.bo.ais;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BSatellite;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AisExtractConfig {

    /**
     * AIS 结尾标识
     */
    private String aisEndMark = null;

    /**
     * GNSS基准时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime gnssDate = null;

    /**
     * 有效数据开始位置
     */
    private Integer dataIdx = null;

    /**
     * AIS 数据截取位置
     */
    private Integer startIdx = 6;

    /**
     * 卫星代号
     */
    private String satCode = null;

    /*=============虚拟字段===============*/
    private String satEnName = null;
    private Long satId = null;
    private Long gnssDateTime = null;

    public void putSatInfo(BSatellite satellite) {
        this.satEnName = satellite.getEnName();
        this.satId = satellite.getId();
        this.gnssDateTime = getGnssDate().atZone(ZoneOffset.ofHours(8)).toInstant().toEpochMilli() / 1000;
    }
}
