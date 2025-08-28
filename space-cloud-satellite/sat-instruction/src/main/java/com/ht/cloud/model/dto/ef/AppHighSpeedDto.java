package com.ht.cloud.model.dto.ef;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.entity.BHighSpeedHistory;
import com.ht.cloud.model.enums.HighSpeedHandle;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
public class AppHighSpeedDto {

    /**
     * 卫星代号
     */
    @NotBlank
    private String satelliteIdentify;

    /**
     * 开始时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @NotNull
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @NotNull
    private LocalDateTime endTime;

    /**
     * 申请描述
     */
    @NotBlank
    private String description;

    /**
     * 文件大小
     */
    @NotNull
    private Long fileSize;

    /**
     * 文件路径
     */
    @NotBlank
    private String filePath;

    /**
     * 文件名
     */
    @NotBlank
    private String fileName;

    public BHighSpeedHistory transEty(String fileName, Long satelliteId) {
        BHighSpeedHistory highSpeedHistory = new BHighSpeedHistory();
        highSpeedHistory.setStatus(HighSpeedHandle.HANDLE);
        highSpeedHistory.setFileName(fileName);
        highSpeedHistory.setFileSize(fileSize);
        highSpeedHistory.setStartTime(startTime);
        highSpeedHistory.setEndTime(endTime);
        highSpeedHistory.setSatelliteId(satelliteId);
        highSpeedHistory.setDescription(description);
        highSpeedHistory.setInsertTime(LocalDateTime.now());
        return highSpeedHistory;

    }
}