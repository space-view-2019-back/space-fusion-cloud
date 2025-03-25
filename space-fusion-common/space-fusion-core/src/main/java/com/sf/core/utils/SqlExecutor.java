package com.sf.core.utils;

import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * @program: sat-manager-cloud-dev
 * @description: SQL 执行工具类，提供通用的 SQL 执行方法
 * @author: JiachengLai
 * @create: 2024-12-23
 **/
@Slf4j
@Component
public class SqlExecutor {
    /**
     * 执行给定的 SQL 语句，并在发生异常时记录异常信息。
     *
     * @param sql 要执行的 SQL 语句
     */
    public static void executeSql(String sql) {
        try {
            SpringUtil.getBean(JdbcTemplate.class).execute(sql);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * 静默地执行给定的 SQL 语句，忽略任何执行过程中发生的异常。
     *
     * @param sql 要执行的 SQL 语句
     */
    public static void executeSqlSilently(String sql) {
        try {
            SpringUtil.getBean(JdbcTemplate.class).execute(sql);
        } catch (Exception e) {
            // 异常被静默处理，无需进一步操作
            log.debug("执行 SQL 时发生异常，但被静默忽略：{}", sql, e);
        }
    }

    /**
     * 执行给定的 SQL 语句，如果发生异常，则直接抛出异常。
     *
     * @param sql 要执行的 SQL 语句
     * @throws Exception 执行 SQL 时发生的异常
     */
    public static void executeSqlOrThrow(String sql) throws Exception {
        SpringUtil.getBean(JdbcTemplate.class).execute(sql);
    }
}
