package com.ht.cloud.constant;

/**
 * redis key规范 项目名简写:微服务名:表名:对应表中列名:对应表中列值 SMC:XX:XX:XX:xxxx
 * 要求key全大写
 */
public class OaRedisGlobalConstant {


    /*
     * ===================== oa-official-manage模块Redis Keys========================================
     */
    public static final String HASH_SMC_OA_LOCK_MEETING_DING_ROBOT_SEND_QUEUE = "SMC:OA:LOCK_MEETING_DING_ROBOT_SEND_QUEUE";

    public static final String STR_SMC_OA_OFFICE_AUDIO_HANDLE_QUEUE = "SMC:OA:OFFICE_AUDIO_HANDLE_QUEUE:";

    public static final String LOCK_MEETING_EXTRACT = "SMC:OA:LOCK_MEETING_EXTRACT:";


    /*
     * ===================== oa-official-manage模块 Redis订阅渠道s========================================
     */
    public static final String TOPIC_OFFICE_AUDIO_FILE_HANDLE = "TOPIC_OFFICE_AUDIO_FILE_HANDLE";

    public static final String TOPIC_OFFICE_AUDIO_HANDLE_RESULT = "TOPIC_OFFICE_AUDIO_HANDLE_RESULT";

    /**
     * 音频流文字接受处理
     */
    public static final String TOPIC_OFFICE_AUDIO_STREAM_NOTIFY = "TOPIC_OFFICE_AUDIO_STREAM_NOTIFY";

    /**
     *音频流处理推送
     */
    public static final String TOPIC_OFFICE_AUDIO_STREAM_HANDLE = "TOPIC_OFFICE_AUDIO_STREAM_HANDLE";

}
