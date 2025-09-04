package com.sf.form.dao.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Delete;

import java.util.List;
import java.util.Map;

/**
 * 动态数据Mapper接口
 * 用于执行动态数据的CRUD操作
 *
 * @author CodeWave
 * @since 2024-01-01
 */
@Mapper
public interface DynamicDataMapper {

    /**
     * 动态插入数据到指定表
     *
     * @param sqlStr 动态生成的INSERT SQL语句
     */
    @Insert("${sqlStr}")
    void insertData(@Param("sqlStr") String sqlStr);

    /**
     * 动态更新数据
     *
     * @param sqlStr 动态生成的UPDATE SQL语句
     */
    @Update("${sqlStr}")
    int updateData(@Param("sqlStr") String sqlStr);

    /**
     * 动态删除数据
     *
     * @param sqlStr 动态生成的DELETE SQL语句
     */
    @Delete("${sqlStr}")
    int deleteData(@Param("sqlStr") String sqlStr);

    /**
     * 动态查询数据
     *
     * @param sqlStr 动态生成的SELECT SQL语句
     * @return 查询结果列表
     */
    @Select("${sqlStr}")
    List<Map<String, Object>> selectData(@Param("sqlStr") String sqlStr);

    /**
     * 动态查询数据总数
     *
     * @param sqlStr 动态生成的COUNT SQL语句
     * @return 总记录数
     */
    @Select("${sqlStr}")
    Long selectDataCount(@Param("sqlStr") String sqlStr);

    /**
     * 根据主键查询单条记录
     *
     * @param tableName 表名
     * @param id 主键ID
     * @return 单条记录数据
     */
    @Select("SELECT * FROM ${tableName} WHERE id = #{id} AND del_flag = 0")
    Map<String, Object> selectById(@Param("tableName") String tableName, @Param("id") String id);

    /**
     * 根据主键逻辑删除记录
     *
     * @param tableName 表名
     * @param id 主键ID
     * @param updateBy 更新人ID
     * @return 影响行数
     */
    @Update("UPDATE ${tableName} SET del_flag = 1, update_by = #{updateBy}, update_time = CURRENT_TIMESTAMP WHERE id = #{id}")
    int logicDeleteById(@Param("tableName") String tableName, @Param("id") String id, @Param("updateBy") String updateBy);

    /**
     * 根据外键查询子表数据
     *
     * @param tableName 子表名
     * @param mainId 主表ID
     * @return 子表数据列表
     */
    @Select("SELECT * FROM ${tableName} WHERE main_id = #{mainId} AND del_flag = 0 ORDER BY create_time")
    List<Map<String, Object>> selectSubDataByMainId(@Param("tableName") String tableName, @Param("mainId") String mainId);

    /**
     * 根据外键逻辑删除子表数据
     *
     * @param tableName 子表名
     * @param mainId 主表ID
     * @param updateBy 更新人ID
     * @return 影响行数
     */
    @Update("UPDATE ${tableName} SET del_flag = 1, update_by = #{updateBy}, update_time = CURRENT_TIMESTAMP WHERE main_id = #{mainId}")
    int logicDeleteSubDataByMainId(@Param("tableName") String tableName, @Param("mainId") String mainId, @Param("updateBy") String updateBy);

    /**
     * 批量插入子表数据
     *
     * @param sqlStr 批量插入的SQL语句
     */
    @Insert("${sqlStr}")
    void batchInsertSubData(@Param("sqlStr") String sqlStr);

    /**
     * 检查记录是否存在
     *
     * @param tableName 表名
     * @param id 主键ID
     * @return 记录数量
     */
    @Select("SELECT COUNT(*) FROM ${tableName} WHERE id = #{id} AND del_flag = 0")
    int checkRecordExists(@Param("tableName") String tableName, @Param("id") String id);
} 