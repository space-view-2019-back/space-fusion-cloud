package com.ht.cloud.model.dto.emposat;

import lombok.Data;

import java.util.List;

/**
 * 卫星任务申请请求体
 * 接口路径: POST /traceplan/external/traceplan/trackApplication
 */
@Data
public class TrackApplyDTO {

    /**
     * 需要申请的圈次集合（必选）
     */
    private List<TrackApplyItemDTO> data;

    @Data
    public static class TrackApplyItemDTO {

        /**
         * 任务圈次id（必选）
         */
        private String planId;

        /**
         * 开始时间，北京时，例：2024-05-10 10:14:33（可选）
         */
        private String startTime;

        /**
         * 结束时间，北京时，例：2024-05-10 10:14:33（可选）
         */
        private String endTime;

        /**
         * 数传开始时间（可选）
         */
        private String scStartTime;

        /**
         * 数传结束时间（可选）
         */
        private String scEndTime;

        /**
         * 实际跟踪开始时间，客户在计划圈次时间内设置跟踪时间（可选）
         */
        private String traceStartTime;

        /**
         * 实际跟踪结束时间，客户在计划圈次时间内设置跟踪时间（可选）
         */
        private String traceEndTime;

        /**
         * 实际数传开始时间，客户在圈次时间内设置跟踪时间（可选）
         */
        private String traceScStartTime;

        /**
         * 实际数传结束时间，客户在圈次时间内设置跟踪时间（可选）
         */
        private String traceScEndTime;

        /**
         * 地面站id（必选），见地面站标识
         */
        private String anteId;

        /**
         * 卫星id（必选），见卫星代号
         */
        private String satId;

        /**
         * 任务频段（必选），可选值：1-X、2-S、3-C、4-Ka、5-UV
         */
        private String taskFreqBand;

        /**
         * 圈号（必选）
         */
        private Integer revNum;

        /**
         * 任务类型（必选），可选值：1-测控、2-遥测、3-数传、4-测控数传、5-低速数传、6-馈电模式
         */
        private Integer taskType;

        /**
         * 任务描述（可选）
         */
        private String taskBrief;

        /**
         * 测控码速率（可选）
         */
        private String bbeCodeRate;

        /**
         * 数传码速率（可选）
         */
        private String ddtCodeRate;

        /**
         * 通道号（可选），数传所用的通道号：0-通道1、1-通道2、2-双通道
         */
        private String channelNo;
    }
}
