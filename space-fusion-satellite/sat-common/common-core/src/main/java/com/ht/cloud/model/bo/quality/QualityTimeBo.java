package com.ht.cloud.model.bo.quality;


import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class QualityTimeBo {

    private LocalDateTime time;

    private QualityInfoBo qualityInfo;

    public QualityTimeBo(String time,QualityInfoBo qualityInfo) {
        this.time = LocalDateTimeUtil.parse(time, DatePattern.NORM_DATETIME_PATTERN);
        this.qualityInfo = qualityInfo;
    }
}
