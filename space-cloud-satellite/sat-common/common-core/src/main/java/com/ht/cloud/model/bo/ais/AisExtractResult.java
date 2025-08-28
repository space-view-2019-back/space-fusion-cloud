package com.ht.cloud.model.bo.ais;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

@Data
@NoArgsConstructor
public class AisExtractResult {
    /**
     * 卫星ID
     */
    @JsonIgnore
    private Long satId;

    /**
     * 开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;

    /**
     * AIS 二进制字符串，需要喊换行 分割
     */
    @JsonIgnore
    private String aisBinData;

    private Map<Integer, AtomicInteger> msgTotalMap;

    private AtomicInteger aisTotal;

    private AtomicInteger errorAisTotal;

    public AisExtractResult(Long satId) {
        this.satId = satId;
    }

    public void putBinDataInfo(LocalDateTime startTime, LocalDateTime endTime, String aisBinData) {
        this.startTime = startTime;
        this.endTime = endTime;
        this.aisBinData = aisBinData;
    }


    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(StrUtil.CRLF + "提取汇总：" + StrUtil.CRLF);
        msgTotalMap.forEach((key, val) -> {
            sb.append(String.format("消息@%s:%s", key, val)).append(StrUtil.CRLF);
        });
        return "AisExtractResult:" +
                ", startTime=" + LocalDateTimeUtil.formatNormal(startTime) +
                ", endTime=" + LocalDateTimeUtil.formatNormal(endTime) +
                ", msgTotalMap=" + sb;
    }
}
