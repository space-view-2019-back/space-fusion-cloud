package com.ht.cloud.model.bo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DataTransFileInfo {

    private Long satelliteId;

    private String sroucePath;

    private String fileName;

    private String outPath;

    private String taskId;

    private String downloadPath;

    private Long dataId;

    private Long stationId;

    private Long insertUserId;

    public DataTransFileInfo(Long satelliteId, String sroucePath, String fileName, String outPath) {
        super();
        this.satelliteId = satelliteId;
        this.sroucePath = sroucePath;
        this.fileName = fileName;
        this.outPath = outPath;
    }

    public DataTransFileInfo(Long satelliteId, String sroucePath, String fileName, String outPath, String taskId) {
        super();
        this.satelliteId = satelliteId;
        this.sroucePath = sroucePath;
        this.fileName = fileName;
        this.outPath = outPath;
        this.taskId = taskId;
    }

    public DataTransFileInfo(Long satelliteId, String sroucePath, String fileName, String outPath, String taskId,
                             String downloadPath) {
        super();
        this.satelliteId = satelliteId;
        this.sroucePath = sroucePath;
        this.fileName = fileName;
        this.outPath = outPath;
        this.taskId = taskId;
        this.downloadPath = downloadPath;
    }

}
