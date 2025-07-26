package com.ht.cloud.model.bo;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class TempFrameSyncConfig {

    /**
     * 卫星id
     */
    private Long satelliteId;

    /**
     * 爬取当前之后的时间，如果未空，则为补全之前一天的时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime dateTime;


    /**
     * 每次爬取间隔的秒值
     */
    private long sec = 60*60*1L;

}
