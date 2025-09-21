package com.ht.cloud.constant;

/**
 * @program: sat-manager-cloud-common-dev
 * @description: TDengine数据库常量
 * @author: JiachengLai
 * @create: 2023-02-22
 **/

public class TDengineConstant {

    /**
     * TDengine 支持的一条 SQL 的最大长度为 1,048,576（1MB）个字符
     */
    public static final int SQL_MAX_LENGTH = 1048576;

    /**
     * 程序中允许的SQL最大长度，留了余量
     */
    public static final int SQL_ALLOWED_MAX_LENGTH = SQL_MAX_LENGTH - 4000;

    /**
     * 插入语句起始头
     */
    public final static String INSERT_SQL_HEADER = "INSERT INTO ";
}
