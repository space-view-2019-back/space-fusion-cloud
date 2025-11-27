package com.sf.schedule.dao.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 动态表Mapper接口
 * 用于执行DDL语句和查询表结构信息
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Mapper
public interface DynamicTableMapper {

    /**
     * 执行DDL语句
     * 用于创建表、删除表、修改表结构等操作
     *
     * @param sqlStr DDL语句
     */
    @Update("${sqlStr}")
    void executeDDL(@Param("sqlStr") String sqlStr);

    /**
     * 检查表是否存在
     *
     * @param tableName 表名
     * @return 表数量（0表示不存在，1表示存在）
     */
    @Select("SELECT COUNT(*) FROM information_schema.tables WHERE table_name = #{tableName} AND table_schema = current_schema()")
    int checkTableExists(@Param("tableName") String tableName);

    /**
     * 查询表的字段信息
     *
     * @param tableName 表名
     * @return 字段信息列表
     */
    @Select("SELECT column_name, data_type, is_nullable, column_default, " +
            "CASE WHEN character_maximum_length IS NOT NULL THEN character_maximum_length " +
            "ELSE numeric_precision END AS max_length " +
            "FROM information_schema.columns " +
            "WHERE table_name = #{tableName} AND table_schema = current_schema() " +
            "ORDER BY ordinal_position")
    List<Map<String, Object>> queryTableColumns(@Param("tableName") String tableName);

    /**
     * 查询数据库中所有动态表
     *
     * @param tablePrefix 表名前缀
     * @return 表名列表
     */
    @Select("SELECT table_name FROM information_schema.tables " +
            "WHERE table_name LIKE #{tablePrefix} AND table_schema = current_schema()")
    List<String> queryDynamicTables(@Param("tablePrefix") String tablePrefix);

    /**
     * 查询表的索引信息
     *
     * @param tableName 表名
     * @return 索引信息列表
     */
    @Select("SELECT indexname, indexdef FROM pg_indexes WHERE tablename = #{tableName}")
    List<Map<String, Object>> queryTableIndexes(@Param("tableName") String tableName);

    /**
     * 查询表的外键信息
     *
     * @param tableName 表名
     * @return 外键信息列表
     */
    @Select("SELECT conname AS constraint_name, " +
            "a.attname AS column_name, " +
            "cl.relname AS foreign_table_name, " +
            "af.attname AS foreign_column_name " +
            "FROM pg_constraint pgc " +
            "JOIN pg_class c ON c.oid = pgc.conrelid " +
            "JOIN pg_class cl ON cl.oid = pgc.confrelid " +
            "JOIN pg_attribute a ON a.attrelid = pgc.conrelid AND a.attnum = pgc.conkey[1] " +
            "JOIN pg_attribute af ON af.attrelid = pgc.confrelid AND af.attnum = pgc.confkey[1] " +
            "WHERE c.relname = #{tableName} AND pgc.contype = 'f'")
    List<Map<String, Object>> queryTableForeignKeys(@Param("tableName") String tableName);
} 