package com.ht.cloud.model.dto;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@NoArgsConstructor
public class SendEfTemplateRequestDtlDto {

    /**
     * 由千星系统按照8511的需求生成指令模板ID
     */
    @NotNull
    private Long templateId;

    /**
     * 任务开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    /**
     * 任务时长（秒）
     */
    @NotNull
    private Integer taskDuration;

    /**
     * 申请描述
     */
    private String description;

    /**
     * 模板内容MAP
     */
    @NotEmpty
    private Map<Long, String> templateOptionMap;

    private LocalDateTime checkTime;

    public void calcCheckTime() {
        this.checkTime = startTime.plusSeconds(taskDuration);
    }

}