package com.ht.cloud.constant;

/**
 * redis key规范 项目名简写:微服务名:表名:对应表中列名:对应表中列值 SMC:TELEMETRY:BPARAM:PARAMID:xxxx
 * 要求key全大写
 */
public class RedisGlobalConstant {

    /*
     * ===================== sat-telemetry模块Redis Keys========================================
     */
    /**
     * key-satelliteId field-pkgCode(paramCode.substring(0,2)) value-bParamsJson
     */
    public static final String HASH_SMC_TELEMETRY_BPARAM_SATELLITEID_PKGCODE_BPARAMS = "SMC:TELEMETRY:BPARAM:SATELLITEID:%s";

    public static final String HASH_SMC_TELEMETRY_QUALITY_INFO = "SMC:TELEMETRY:QUALITY_INFO:%s";


    /**
     * key-satelliteId field-paraCode value-bParamJson
     */
    public static final String HASH_SMC_TELEMETRY_BPARAM_SATELLITEID_PARACODE_BPARAM = "SMC:TELEMETRY:BPARAM:SATELLITEID:%s";

    public static final String HASH_SMC_TELEMETRY_SATELLITE_ERROR_PARAM = "SMC:TELEMETRY:SATELLITE_ERROR_PARAM:%s";

    /**
     * 待解析入库的数传包
     */
    public static final String HASH_SMS_TELEMETRY_DATA_TRANS_PACKAGE = "SMC:TELEMETRY:DATA_TRANS_PACKAGE";


    /**
     * 离指定时间最近的两行数
     * key-指定时间
     * value-TLE
     */
    public static final String HASH_SMC_TELEMETRY_TLE_CACHE = "SMC:TELEMETRY:TLE:CACHE";
    /* ================== sat-information模块Redis Keys ======================= */

    /**
     * key-d_enumerate lable
     * value - d_enumerate
     */
    public static String HASH_SMC_INFORMATION_DENUMERATE_LABLE = "SMC:INFORMATION:DENUMERATE:LABLE:%S";


    /**
     * key-d_enumerate lable
     * value - d_enumerate
     */
    public static String HASH_SMC_INFORMATION_RECEIVE_TELEMETRY = "SMC:INFORMATION:RECEIVE_TELEMETRY";

    /**
     * key-b_satellite id value - b_satellite
     */
    public static String HASH_SMC_COMMON_BSATELLITE = "SMC:COMMON:BSATELLITE";

    /**
     * FTP扫描表级锁 key ftp——id
     */
    public static final String STRING_SMC_COMMON_SCAN_FTP_LOCK = "SMC:COMMON:SCAN_FTP:LOCK:%s";

    /**
     * FTP扫描文件锁 key fileName
     */
    public static final String STRING_SMC_COMMON_FTP_FILE_LOCK = "SMC:COMMON:FTP_FILE:LOCK:%s";

    /**
     * key-b_satellite id value - b_satellite
     */
    public static String HASH_SMC_COMMON_STATION = "SMC:COMMON:STATION";

    /**
     * 天气缓存
     */
    public static String STRING_SMC_COMMON_WEATHER_INFO = "SMC:COMMON:WEATHER_INFO";

    /**
     * key1 satellite_id key2 robot level 钉钉机器人缓存信息 卫星--机器人信息类型
     */
    public static String HASH_SMC_INFORMATION_DING_TALK_ROBOT_SATELLITE_ID_MSG_TYPE = "SMC:INFORMATION:DINGTALKROBOT:SATELLITEID:%s:MSG_TYPE:%s";

    /**
     * key-server name INFORMATION 服务启动锁
     */
    public static String STRING_SMC_INFORMATION_SERVER_LOCK = "SMC:INFORMATION:SERVERLOCK:%s";

    /**
     * key-server name INFORMATION 服务日志标记
     */
    public static String STRING_SMC_INFORMATION_SERVER_LOG = "SMC:INFORMATION:SERVERLOG:%s";

    /**
     * key - robot id 钉钉机器人发送消息数量记录
     */
    public static String STRING_SMC_INFORMATION_DING_TALK_ROBOT_MSG_COUNT = "SMC:INFORMATION:DINGTALKROBOT:MSGCOUNT:%s";

    /**
     * key-server name INFORMATION 卫星没有可读数据时的统计  卫星英文名
     */
    public static String STRING_SMC_INFORMATION_SERVER_COUNT_TELEMETRY = "SMC:INFORMATION:SERVER_COUNT:TELEMETRY:%s";


    /**
     * key-server name INFORMATION 卫星数据遥测接收标识 key: TCP ID + 卫星ID
     */
    public static String STRING_SMC_INFORMATION_SATELLITE_RECEIVE_DATA = "SMC:INFORMATION:SATELLITE_RECEIVE_DATA:%s#%s";

    /**
     * key-server name INFORMATION 23所实时数传缓存圈次KEY
     */
    public static String STRING_SMC_INFORMATION_23DATA_TRANS_NOTIFY = "SMC:INFORMATION:23DATA_TRANS:NOTIFY:%s";


    /**
     * key-server name INFORMATION 卫星使用的地面站标识
     */
    public static String STRING_SMC_INFORMATION_RECEIVE_STATION = "SMC:INFORMATION:RECEIVE_STATION:%s:";

    /**
     * 卫星接收标识,放serviceID
     */
    public static String STRING_SMC_INFORMATION_RECEIVE_SATELLITE_MARK = "SMC:INFORMATION:RECEIVE:SATELLITE_MARK:%s";

    /**
     * key-server name INFORMATION 地面站标识接收时长
     */
    public static String HASH_SMC_INFORMATION_RECEIVE_STATION = "SMC:INFORMATION:RECEIVE:STATION:%s";


    /**
     * key-server name INFORMATION 卫星接受遥测帧开始时间
     */
    public static String HASH_SMC_INFORMATION_SERVER_TIME_TELEMETRY = "SMC:INFORMATION:SERVERTIME:TELEMETRY:%s";

    /**
     * key-server name INFORMATION 卫星接受遥测帧开始时间
     */
    public static String HASH_SMC_INFORMATION_SERVER_TIME_DATA_TRANS = "SMC:INFORMATION:SERVERTIME:DATA_TRANS:%s";

    /**
     * SATELLITE ID 卫星ID 存放当前卫星过境圈次
     */
    public static String STRING_SMC_INFORMATION_SATELLITE_TELEMETRY_PLAN = "SMC:INFORMATION:SATELLITE:TELEMETRY_PLAN:%s";

    /**
     * 标识供应商下的卫星过境，主要用于寰宇切换密钥时的判断
     */
    public static String STRING_SMC_INFORMATION_RECEIVE_ING_PRO_ID_SAT_ID = "SMC:INFORMATION:RECEIVE_ING:%s_%s";

    /**
     * 缓存测控中心应答状态
     */
    public static String STRING_SMC_INFORMATION_PROVIDER_ACK = "SMC:INFORMATION:PROVIDER_ACK:%s@%s";

    /**
     * key Provider enname  存放供应商的的包序号
     */
    public static String STRING_SMC_INFORMATION_PROVIDER_PACKAGE_SEQUENCE = "SMC:INFORMATION:PROVIDER:PACKAGESEQUENCE:%s";

    /**
     * key Provider ID  !!!!!!!
     */
    public static String HASH_SMC_INFORMATION_LINKSTATUS_PROVIDER_ID = "SMC:INFORMATION:LINKSTATUS:PROVIDER_ID:%s";

    /**
     * TCP连接状态 (KEY: TCP—ID)
     */
    public static String HASH_SMC_INFORMATION_TCP_LINK_STATUS = "SMC:INFORMATION:TCP_LINK_STATUS:%s";

    /**
     * key Provider ID
     */
    public static String HASH_SMC_INFORMATION_SECRET_KEY_PROVIDER_ID = "SMC:INFORMATION:SECRET_KEY:PROVIDER_ID";

    /**
     * 遥测数据缓存KEY
     */
    public static String LIST_SMC_INFORMATION_TELEMETRY_DATA = "SMC:INFORMATION:TELEMETRY_DATA:%s:%s";

    /**
     * 实时数传数据缓存KEY
     */
    public static String LIST_SMC_INFORMATION_TRANS_DATA = "SMC:INFORMATION:TRANS_DATA:%s";


    /* ===================== sat-health-monitor模块Redis Keys======================================== */
    /**
     * 圈次错误标识
     */
    public static final String HASH_SMC_HEALTHMONITOR_TELEMETRY_PLAN_ERROR = "SMC:HEALTHMONITOR:TELEMETRY_PLAN_ERROR:%s";

    /**
     * 实时遥测参数数据缓存（新进数据）
     */
    public static final String HASH_SMC_HEALTHMONITOR_PARAMDATA_PARAMID = "SMC:HEALTHMONITOR:PARAMDATA:PARAMID";

    public static final String HASH_SMC_HEALTHMONITOR_PARAMDATA_PARAMID_DELAYED = "SMC:HEALTHMONITOR:PARAMDATA:PARAMID:DELAYED";

    public static final String HASH_SMC_HEALTHMONITOR_PARAMDATA_PARAMID_RANGECHECK = "SMC:HEALTHMONITOR:PARAMDATA:PARAMID:RANGECHECK";

    public static final String HASH_SMC_HEALTHMONITOR_TELEMETRY_SUBSCRIBE = "SMC:HEALTHMONITOR:TELEMETRY_SUBSCRIBE:%s";

    public static final String HASH_SMC_HEALTHMONITOR_PARAM_PARAMID = "SMC:HEALTHMONITOR:PARAM:PARAMID";

    /**
     * 缓存参数ID 对应的订阅用户信息
     */
    public static final String HASH_SMC_HEALTHMONITOR_USERPARAM_ID = "SMC:HEALTHMONITOR:USERPARAM:PARAMID";

    /**
     * 健康状态判读历史异常报错值
     * field-paramRuleId
     * value-报错paramData源码值
     */
    public static final String HASH_SMC_HEALTHMONITOR_PARAMRULE_HISTORY_ERROR = "SMC:HEALTHMONITOR:PARAMRULE:HISTORYERROR";

    /**
     * 参数ID与订阅规则id的关联
     * value-subscribeIds
     */
    public static final String SET_SMC_HEALTHMONITOR_CHECKPARAM_SUBSCRIBEID = "SMC:HEALTHMONITOR:CHECKPARAM:SUBSCRIBEID:%s";

    /**
     * 订阅id与判读订阅之间的关联
     * field-subscribeId value-CheckSubscribe
     */
    public static final String HASH_SMC_HEALTHMONITOR_CHECKSUBSCRIBE_SUBSCRIBEID = "SMC:HEALTHMONITOR:CHECKSUBSCRIBE:SUBSCRIBEID";

    /* ===================== sat-data-transmission模块Redis Keys ======================================== */
    /**
     * field-satelliteId value-BDataTransmissionFrameConfigs
     */
    public static final String HASH_SMC_DATATRANSMISSION_BDATATRANSMISSIONFRAMECONFIG = "SMC:DATATRANSMISSION:BDATATRANSMISSIONFRAMECONFIG";

    /**
     * 分包队列redis
     */
    public static final String HASH_SMC_DATATRANSMISSION_QUEUE = "SMC:DATATRANSMISSION:QUEUE";

    public static final String HASH_SMC_2CUSTOMIZED23_DATA_PKG_QUEUE = "SMC:CUSTOMIZED23:DATA_PKG_QUEUE";

    /* ======================sat-user======================= */
    /**
     * key paramId 缓存用户订阅的参数信息
     */
    public static final String HASH_SMC_USER_USERPARAM = "SMC:USER:USERPARAM:USERID";

    public static final String HASH_SMC_USER_USER = "SMC:USER:USER:USERID";

    /**
     * 用户登录 包缓存信息
     */
    public static final String HASH_SMC_USER_SATELLITE_CACHE = "SMC:USER:USER:SATELLITE_CACHE:%s:%s";

    public static final String STRING_SMC_USER_DINGDING_TOKEN = "SMC:USER:DINGDING_TOKEN";

    public static final String STRING_SMC_USER_MOBILE_LOGIN = "SMC:USER:MOBILE_LOGIN:%s";

    public static final String STRING_SMC_USER_RECAPTCHA = "SMC:USER:RECAPTCHA:%s";
    public static final String STRING_SMC_USER_MOBILE_LOCK = "SMC:USER:MOBILE_LOCK:%s";


    /* ====================sat-instruction======================= */
    /**
     * SATELLITEID 卫星ID TYPE:1-前判 2-后判 3-公共前判 4-公共后判 ID: b_instruction
     * 获取对应的BInstructionRule的对象
     */
    public static String HASH_SMC_INSTRUCTION_SEND_RULE_TYPE = "SMC:INSTRUCTION:SEND_RULE:SATELLITE_%s:TYPE:%s";


    /**
     * 指令上行状态
     */
    public static String STRING_SMC_SATELLITE_UP_STATUS = "SMC:SATELLITE:UP_STATUS:%s";


    /* ====================sat-task======================= */

    /**
     * SATELLITEID 卫星ID 存放当前卫星过境圈次
     */
    public static String HASH_SMC_TASK_STATION_PROVIDER = "SMC:TASK:STATION:PROVIDER";

    /* ====================sat-customized-23======================= */
    /**
     * 文件名缓存
     */
    public static String STRING_SMC_FTP_FILE_TIME = "SMC:CUSTOMIZED23:FTP_FILE_TIME:%S";

    /**
     * 文件更新时间缓存
     */
    public static String HASH_SMC_FTP_FILE_TIME_CACHE = "SMC:CUSTOMIZED23:FTP_FILE_TIME_CACHE:%s";
    /**
     * 需上报给23所的异常日志
     */
    public static String LIST_SMC_ERROR_LOGS = "SMC:CUSTOMIZED23:ERROR_LOGS";

    /**
     * 指令AES秘钥
     */
    public static final String HASH_SMC_INSTRUCTION_AES_KEY = "SMC:INSTRUCTION:AES_KEY";

    /* ======================= sat-image-processor ========================= */
    /**
     * 文件处理状态
     */
    public static String STRING_SMC_IMAGE_PROCESSOR_FILE = "SMC:IMAGE_PROCESSOR:FILE_%s:%s";

    /*
     * ===================== sat-AIT模块Redis Keys========================================
     */
    /**
     * 数据存储
     */
    public static final String STRING_AIT_DATA_STORAGE = "SMC:AIT:DATA_STORAGE";

    /**
     * 消息接收
     */
    public static final String STRING_AIT_MESSAGE_RECEIVE = "SMC:AIT:MESSAGE_RECEIVE";

    /**
     * 消息发送
     */
    public static final String STRING_AIT_MESSAGE_SEND = "SMC:AIT:MESSAGE_SEND";

    /*
     * ===================== sat-basic模块Redis Keys========================================
     */

    public static String STRING_SMC_BASIC_PARAM_REPORT = "SMC:ASIC:PARAM_REPORT:%s";

    /**
     * 用户资源列表
     */
    public static String HASH_SMC_BASIC_USER_RESOURCE_CODE = "SMC:BASIC:USER_RESOURCE_CODE";

    /**
     * 用户权限列表
     */
    public static String HASH_SMC_BASIC_USER_PERMISSION_API = "SMC:BASIC:USER_PERMISSION_API";

    /**
     * 用户卫星权限列表
     */
    public static String HASH_SMC_BASIC_USER_PERMISSION_SATELLITE = "SMC:BASIC:USER_PERMISSION_SATELLITE:";

    /**
     * 用户参数
     */
    public static String HASH_SMC_BASIC_USER_PARAM = "SMC:BASIC:USER_PARAM:";

    /**
     * 用户指令
     */
    public static String HASH_SMC_BASIC_USER_INSTRUCTION = "SMC:BASIC:USER_INSTRUCTION:";

    /**
     * 系统资源路径(鉴权使用)
     */
    public static String HASH_SMC_BASIC_PERMISSION_RESOURCE_API = "SMC:BASIC:PERMISSION_RESOURCE_API";

    /**
     * 系统资源菜单(添加资源使用)
     */
    public static String HASH_SMC_BASIC_PERMISSION_RESOURCE_MENU = "SMC:BASIC:PERMISSION_RESOURCE_MENU";

    /**
     * 权限API订阅
     */
    public static final String TOPIC_SYS_PERMISSION_API_MESSAGE_SEND = "TOPIC:SYS:PERMISSION_API_MESSAGE_SEND";

    /**
     * 权限API订阅(网关会去处理)
     */
    public static final String TOPIC_SF_CORE_PERMISSION_API_SYNC = "TOPIC_SF_CORE_PERMISSION_API_SYNC";

    /*
     * ===================== ais-monitor模块Redis Keys========================================
     */

    public static final String HASH_SMS_AIS_MONITOR_AIS_PUSH_QUEUE = "SMC:AIS_MONITOR:AIS_PUSH_QUEUE";


    /*
     * ===================== ais-handle模块Redis Keys========================================
     */

    public static final String HASH_SMS_AIS_HANDLE_AIS_PARSE_QUEUE = "SMC:AIS_HANDLE:AIS_PARSE_QUEUE";

    public static final long HOUR_6 = 60 * 60 * 6;


    /*
     * ===================== sat-instruction模块Redis Keys========================================
     */
    public static final String HASH_SMC_INSTRUCTION_SEND_QUEUE = "SMC:INSTRUCTION:SEND_QUEUE";


    /*
     * ===================== Topic  Redis Keys========================================
     */

    /**
     * 遥测帧质量总图
     */
    public static final String TOPIC_INFORMATION_QUALITY_MESSAGE_SEND = "TOPIC:INFORMATION:QUALITY_MESSAGE_SEND";

    /**
     * 请求API地址缓存(网关缓存用)
     */
    public static String HASH_SMC_SYS_PERMISSION_API = "SMC:SYS:PERMISSION_API";


}
