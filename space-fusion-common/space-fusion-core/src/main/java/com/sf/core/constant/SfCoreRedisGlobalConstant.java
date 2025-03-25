package com.sf.core.constant;

/**
 * redis key规范 项目名简写:微服务名:表名:对应表中列名:对应表中列值 SMC:TELEMETRY:BPARAM:PARAMID:xxxx
 * 要求key全大写
 */
public class SfCoreRedisGlobalConstant {


    /**
     * 系统资源路径(鉴权使用)
     */
    public static String HASH_SMC_SF_CORE_PERMISSION_RESOURCE_API = "SMC:SF_CORE:PERMISSION_RESOURCE_API";

    /**
     * 系统资源菜单(添加资源使用)
     * 服务：
     * 路由地址
     */
    public static String HASH_SMC_SF_CORE_PERMISSION_RESOURCE_MENU = "SMC:SF_CORE:PERMISSION_RESOURCE_MENU";

    /**
     * 系统资源菜单(添加资源使用)  模块
     */
    public static String HASH_SMC_SF_CORE_MODULE = "SMC:SF_CORE:MODULE";

    /**
     * 系统资源菜单(添加资源使用)  模块-服务列表
     */
    public static String HASH_SMC_SF_CORE_MODULE_SERVER = "SMC:SF_CORE:MODULE_SERVER:%s";

    /**
     * 权限API订阅(网关会去处理)
     */
    public static final String TOPIC_SF_CORE_PERMISSION_API_SYNC = "TOPIC_SF_CORE_PERMISSION_API_SYNC";


    /**
     * 请求API地址缓存(网关缓存用)
     */
    public static String HASH_SMC_GATEWAY_PERMISSION_API = "SMC:GATEWAY:PERMISSION_API";

    /**
     * 用户权限列表
     */
    public static String HASH_SMC_SF_BASIC_USER_PERMISSION_API = "SMC:SF_BASIC:USER_PERMISSION_API";


}
