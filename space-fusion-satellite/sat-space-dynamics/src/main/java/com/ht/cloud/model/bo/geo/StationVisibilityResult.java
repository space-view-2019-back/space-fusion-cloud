package com.ht.cloud.model.bo.geo;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.entity.BTle;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

/**
 * @program: sat-manager-cloud
 * @description: 可见性分析结果
 * @author: JiachengLai
 * @create: 2021-04-25
 **/

@Data
public class StationVisibilityResult {
    /**
     * 目标名称
     */
    private String targetName;

    /**
     * 目标类型，例如地面站、成像点目标
     * 1-地面站
     * 2-成像点
     */
    private Integer targetType;

    /**
     * 目标id，例如地面站类型则对应b_station表id
     */
    private Long targetId;

    /**
     * 若目标是地面站，则有地面站运营商
     */
    private String targetProvider;

    /**
     * 开始时间（UTC+8）
     */
    private LocalDateTime startTime;

    /**
     * 结束时间（UTC+8）
     */
    private LocalDateTime endTime;

    /**
     * 可见时间，单位为分钟
     */
    private Double duration;

    /**
     * 最大仰角
     */
    private Double maxElevation;

    /**
     * 最小仰角
     */
    private Double minElevation;

    /**
     * 执行的任务类型（例如：测控、数传）
     */
    private String taskType;

    /**
     * 圈号
     */
    private String periodNum;

    /**
     * 使用两行
     */
    private BTle tle;

    public void printMsg() {
        System.out.printf("[%s] 任务时段: %s ~ %s,过境时长 %s%n",targetName, LocalDateTimeUtil.formatNormal(startTime), LocalDateTimeUtil.formatNormal(endTime),duration);
    }
}
