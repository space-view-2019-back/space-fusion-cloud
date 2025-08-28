package com.ht.cloud.telemetry;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description: 遥测帧质量数据（每秒一个此数据，用于前端遥测帧质量柱状图显示）
 * @author: JiachengLai
 * @create: 2021-05-25
 **/

@Data
@AllArgsConstructor
public class FrameQualityData {
    private LocalDateTime current;
    private Integer rightCount;
    private Integer wrongCount;
    private Integer emptyCount;

    public void addRightCount() {
        this.rightCount++;
    }

    public void addWrongCount() {
        this.wrongCount++;
    }

    public void addEmptyCount() {
        this.emptyCount++;
    }
}
