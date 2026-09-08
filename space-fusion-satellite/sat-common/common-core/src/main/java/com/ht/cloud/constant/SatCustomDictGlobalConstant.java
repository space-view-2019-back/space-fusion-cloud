package com.ht.cloud.constant;

public class SatCustomDictGlobalConstant {

    /**
     * 卫星运管人员配置
     */
    public static final String SATELLITE_YG_USERS = "SATELLITE_YG_USERS";


    /**
     * 运管系统样例配置
     */
    public static final String SATELLITE_DEMO_CONFIG = "SATELLITE_DEMO_CONFIG";

    /**
     * 8511卫星授权
     */
    public static final String SATELLITE_LIST_8511 = "SATELLITE_LIST_8511";

    /**
     * 卫星部件配置
     */
    public static final String SATELLITE_UNIT_CONFIG = "SATELLITE_UNIT_CONFIG";

    /**
     * 指令发送配置
     */
    public static final String INSTRUCTION_QUEUE_SEND_CFG = "INSTRUCTION_QUEUE_SEND_CFG";

    /**
     * 指令模板中的数据块格式含有PP载荷拆分（无配置，使用默认的，有配置使用新的协议）
     */
    public static final String INS_TEMPLATE_CUSTOM_TMP_BLOCK_CFG = "INS_TEMPLATE_CUSTOM_TMP_BLOCK_CFG";

    /**
     * 指令模板中的数据块格式（无配置，使用默认的，有配置使用新的协议）
     */
    public static final String INS_TEMPLATE_CUSTOM_BLOCK_CFG = "INS_TEMPLATE_CUSTOM_BLOCK_CFG";

    /**
     * 出境时间间隔
     */
    public static final String TELEMETRY_EXIT_TIME = "TELEMETRY_EXIT_TIME";

    /**
     * 卫星遥控AES秘钥
     */
    public static final String SAT_AES_KEY = "SAT_AES_KEY";

    /**
     * 遥测参数AI智能算法推荐请求地址
     */
    public static final String AI_WATCH_RULE_NOTIFY_CONFIG = "AI_WATCH_RULE_NOTIFY_CONFIG";


    /**
     * 参数判断规则通知配置
     */
    public static final String WATCH_RULE_NOTIFY_CONFIG = "WATCH_RULE_NOTIFY_CONFIG";

    /**
     * DCS数据推送卫星列表
     */
    public static final String DCS_PUSH_LIST = "DCS_PUSH_LIST";

    /**
     * HY卫星自动任务
     */
    public static final String SATELLITE_AUTO_LIST_HY = "SATELLITE_AUTO_LIST_HY";

    /**
     * 遥测计划检查卫星列表（value 为卫星 en_name 字符串数组）
     */
    public static final String TELEMETRY_PLAN_CHECK_SAT_LIST = "TELEMETRY_PLAN_CHECK_SAT_LIST";

    /**
     * 微厘轨控计划
     */
    public static final String ALNES_ORBIT_CTL_CFG = "ALNES_ORBIT_CTL_CFG";


    /**
     * 微厘(组网)轨控计划
     */
    public static final String ALNES_ORBIT_GROUP_CTL_CFG = "ALNES_ORBIT_GROUP_CTL_CFG";


    /**
     * ZTE推送配置
     */
    public static final String ZTE_PUSH_CONFIG = "ZTE_PUSH_CONFIG";

    /**
     * 微厘推送渠道，可操作人员
     */
    public static final String ALNES_PUSH_CHANNEL_USER = "ALNES_PUSH_CHANNEL_USER";


    /**
     * 数传圈次核对-卫星代号映射（Excel卫星代号->数据库代号，JSON存储）
     */
    public static final String DATA_TRANS_SAT_CODE_MAP = "DATA_TRANS_SAT_CODE_MAP";

    /**
     * 数传圈次核对-卫星名称映射（Excel卫星名称->数据库代号，JSON存储）
     */
    public static final String DATA_TRANS_SAT_NAME_MAP = "DATA_TRANS_SAT_NAME_MAP";

    /**
     * 卫星数据分析-卫星服务商映射（卫星中文名->服务商，JSON存储）
     */
    public static final String SATELLITE_PROVIDER_MAP = "SATELLITE_PROVIDER_MAP";


    //d_enumerate 保留一条数据即可
    //    INSERT INTO "public"."d_enumerate" ("id", "name", "label", "value", "sort", "status") VALUES (20241218, '内置请求用户', 'DATA_HANDLE_CFG', '{"reqHost":"http://8.163.24.52:31433/","reqUser":"qxtm0412","reqPwd":"qxtm041250772"}', 0, 1);

}
