package com.sf.basic.constant;

/**
 * redis key规范 项目名简写:微服务名:表名:对应表中列名:对应表中列值 SMC:TELEMETRY:BPARAM:PARAMID:xxxx
 * 要求key全大写
 */
public class RedisGlobalConstant {

    /**
     * 用户资源列表
     */
    public static String HASH_SMC_SF_BASIC_USER_RESOURCE_CODE = "SMC:SF_BASIC:USER_RESOURCE_CODE:%s";

    /**
     * 用户卫星权限列表
     */
    public static String HASH_SMC_SF_BASIC_USER_PERMISSION_SATELLITE = "SMC:SF_BASIC:USER_PERMISSION_SATELLITE:%s";

    /**
     * 用户参数
     */
    public static String HASH_SMC_SF_BASIC_USER_PARAM = "SMC:SF_BASIC:USER_PARAM:";


    /**
     * 用户锁
     */
    public static final String STRING_SMC_SF_BASIC_MOBILE_LOCK = "SMC:SF_BASIC:MOBILE_LOCK:%s";


    /**
     * 用户验证码缓存
     */
    public static final String STRING_SMC_USER_MOBILE_CAPTCHA = "SMC:USER:MOBILE_CAPTCHA:%s";

}
