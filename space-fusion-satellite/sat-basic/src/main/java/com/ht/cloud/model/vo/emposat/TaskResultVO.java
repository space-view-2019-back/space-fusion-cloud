package com.ht.cloud.model.vo.emposat;

import lombok.Data;

import java.util.List;

/**
 * 任务申请/修改/取消接口响应VO
 * 三个接口返回结构一致
 */
@Data
public class TaskResultVO {

    /**
     * 接收响应码（必选），成功200，失败为400、500等
     */
    private Integer code;

    /**
     * 响应说明（必选），响应失败时返回失败原因
     */
    private String msg;

    /**
     * 返回信息（必选）
     */
    private TaskResultData data;

    @Data
    public static class TaskResultData {

        /**
         * 成功集合（必选）
         */
        private List<SuccessItem> success;

        /**
         * 失败集合（必选）
         */
        private List<FailItem> fail;
    }

    @Data
    public static class SuccessItem {

        /**
         * 圈次编号（必选）
         */
        private String planId;
    }

    @Data
    public static class FailItem {

        /**
         * 圈次编号（必选）
         */
        private String planId;

        /**
         * 失败原因（必选）
         */
        private String reason;
    }
}
