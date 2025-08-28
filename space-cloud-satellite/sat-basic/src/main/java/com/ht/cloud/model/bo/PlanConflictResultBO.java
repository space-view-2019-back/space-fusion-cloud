package com.ht.cloud.model.bo;

import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.model.entity.BImagingTask;
import com.ht.cloud.model.entity.BTelemetryPlan;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2022-03-09
 **/

@Data
public class PlanConflictResultBO {
    /**
     * 前端传递过来的唯一任务id
     */
    private String key;

    /**
     * 是否存在冲突
     */
    private Boolean isConflicting = false;

    /**
     * 冲突描述
     */
    private String conflictDescription;

    /**
     * 冲突测控任务
     */
    private List<BTelemetryPlan> telemetryPlans = new ArrayList<>();

    /**
     * 冲突数传任务
     */
    private List<BDataTransmissionTask> dataTransmissionTasks = new ArrayList<>();

    /**
     * 冲突成像任务
     */
    private List<BImagingTask> imagingTasks = new ArrayList<>();
}
