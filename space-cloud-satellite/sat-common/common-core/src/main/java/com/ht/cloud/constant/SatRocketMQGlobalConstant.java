package com.ht.cloud.constant;

/**
 * Rocketmq推送常量类
 */
public class SatRocketMQGlobalConstant {
    /**
     * 钉钉机器人推送渠道号
     * 推送内容： DingTalkMessage
     */
    public static final String TOPIC_DING_TALK_MSG = "topic_ding_talk_msg_";
    public static final String CONSUMER_DING_TALK_MSG_GROUP = "consumer_ding_talk_msg_group_";

    /**
     * websocket推送渠道号
     * 推送内容： WebSocketMessage
     */
    public static final String TOPIC_WEBSOCKET_PUSH_MSG = "topic_websocket_push_msg";
    public static final String CONSUMER_WEBSOCKET_PUSH_MSG_GROUP = "consumer_websocket_push_msg_group";

    /**
     * 服务日志推送渠道号
     * 推送内容： SServiceLog
     */
    public static final String TOPIC_SERVICE_LOG_MSG = "topic_service_log_msg";
    public static final String CONSUMER_SERVICE_LOG_MSG_GROUP = "consumer_service_log_msg_group";

    /**
     * 常规遥测帧数据推送渠道号
     * 推送内容： 遥测帧数据
     */
    public static final String TOPIC_TELEMETRY_FRAME_DATA_MSG = "topic_telemetry_frame_data_msg_";
    public static final String CONSUMER_TELEMETRY_FRAME_DATA_MSG_GROUP = "consumer_telemetry_frame_data_msg_group_";


    /**
     * tcp数据推送渠道号
     * 推送内容： TCP数据
     */
    public static final String TOPIC_TCP_CAN_DATA_MSG = "topic_tcp_can_data_msg";
    public static final String CONSUMER_TCP_CAN_DATA_MSG_GROUP = "consumer_tcp_can_data_msg_group";

    /**
     * 指令健康状态判读前判渠道号
     */
    public static final String TOPIC_INSTRUCTION_STATUS_MSG = "topic_instruction_status_msg";
    public static final String CONSUMER_INSTRUCTION_STATUS_MSG_GROUP = "consumer_instruction_status_msg_group";

    /**
     * 解图发布至GeoServer推送渠道号
     */
    public static final String TOPIC_RELEASE_GEO_MSG = "topic_release_geo_msg";
    public static final String CONSUMER_RELEASE_GEO_MSG = "consumer_release_geo_msg";

    /**
     * AIS数据推送渠道号
     */
    public static final String TOPIC_RELEASE_AIS_MSG = "topic_release_ais_msg";
    public static final String CONSUMER_RELEASE_AIS_MSG = "consumer_release_ais_msg";

    /**
     * 数据实时消息推送渠道号
     * 推送内容： DataTransmissionMessageBO
     */
    public static final String TOPIC_DATA_TRANSMISSION_MSG = "topic_data_transmission_msg_";
    public static final String CONSUMER_DATA_TRANSMISSION_MSG_GROUP = "consumer_data_transmission_msg_group_";

    /**
     * 虚拟信道消息推送渠道号
     * 推送内容： ChannelDatPushInfo
     */
    public static final String TOPIC_CHANNEL_DATA_MSG = "topic_channel_data_msg_";
    public static final String CONSUMER_CHANNEL_DATA_MSG_GROUP = "consumer_channel_data_msg_group_";

    /**
     * PostgreSQL遥测帧入库数据推送渠道号
     * 推送内容：遥测帧数据
     */
    public static final String TOPIC_POSTGRESQL_FRAME_DATA_SAVE_MSG = "topic_postgresql_frame_data_save_msg";
    public static final String CONSUMER_POSTGRESQL_FRAME_DATA_SAVE_MSG_GROUP = "consumer_postgresql_frame_data_save_msg_group";

    /**
     * PostgreSQL遥测包入库数据推送渠道号
     * 推送内容：遥测包数据
     */
    public static final String TOPIC_POSTGRESQL_PACKAGE_DATA_SAVE_MSG = "topic_postgresql_package_data_save_msg";
    public static final String CONSUMER_POSTGRESQL_PACKAGE_DATA_SAVE_MSG_GROUP = "consumer_postgresql_package_data_save_msg_group";

    /**
     * TDengine遥测帧入库数据推送渠道号
     * 推送内容：遥测帧数据
     */
    public static final String TOPIC_TDENGINE_FRAME_DATA_SAVE_MSG = "topic_tdengine_frame_data_save_msg";
    public static final String CONSUMER_TDENGINE_FRAME_DATA_SAVE_MSG_GROUP = "consumer_tdengine_frame_data_save_msg_group";

    /**
     * TDengine遥测包入库数据推送渠道号
     * 推送内容：遥测包数据
     */
    public static final String TOPIC_TDENGINE_PACKAGE_DATA_SAVE_MSG = "topic_tdengine_package_data_save_msg";
    public static final String CONSUMER_TDENGINE_PACKAGE_DATA_SAVE_MSG_GROUP = "consumer_tdengine_package_data_save_msg_group";
}
