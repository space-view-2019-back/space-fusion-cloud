package com.sf.suite.constant;

/**
 * redis key规范 项目名简写:微服务名:表名:对应表中列名:对应表中列值 SMC:TELEMETRY:BPARAM:PARAMID:xxxx
 * 要求key全大写
 */
public class SfSuiteRedisGlobalConstant {

    /**
     * 文件监听渠道
     */
    public static final String TOPIC_SF_SUITE_FILE_MONITOR_HANDLE = "TOPIC_SF_SUITE_FILE_MONITOR_HANDLE";

    /**
     * 文接收渠道
     */
    public static final String TOPIC_SF_SUITE_FILE_MONITOR_RECEIVE = "TOPIC_SF_SUITE_FILE_MONITOR_RECEIVE";

    /**
     * 文件异常判断提示词
     */
    public static final String SF_SUITE_FILE_MONITOR_EXCEPTION_PROMPTS = "SF_SUITE_FILE_MONITOR_EXCEPTION_PROMPTS";


    /**
     * 文件处理线程的数量统计
     */
    public static final String SF_SUITE_FILE_MONITOR_HANDLE_COUNT = "SF_SUITE_FILE_MONITOR_HANDLE_COUNT";


}
