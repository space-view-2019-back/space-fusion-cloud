package com.sf.form.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.sf.form.model.dto.DynamicDataQueryDTO;
import com.sf.form.model.vo.DynamicDataVO;

import java.util.Map;

/**
 * 动态数据Service接口
 * 定义动态数据CRUD的业务逻辑方法
 *
 * @author CodeWave
 * @since 2024-01-01
 */
public interface IDynamicDataService {

    /**
     * 插入动态表单数据
     * 支持主表和子表数据的同时插入
     *
     * @param formId 表单ID
     * @param insertDTO 插入数据DTO
     * @return 插入成功的数据ID
     */
    String insertData(String formId, DynamicDataInsertDTO insertDTO);

    /**
     * 更新动态表单数据
     * 支持主表和子表数据的同时更新
     *
     * @param formId 表单ID
     * @param dataId 数据ID
     * @param insertDTO 更新数据DTO
     * @return 是否更新成功
     */
    boolean updateData(String formId, String dataId, DynamicDataInsertDTO insertDTO);

    /**
     * 逻辑删除动态表单数据
     * 同时删除主表和子表数据
     *
     * @param formId 表单ID
     * @param dataId 数据ID
     * @param operatorId 操作人ID
     * @return 是否删除成功
     */
    boolean deleteData(String formId, String dataId, String operatorId);

    /**
     * 根据ID查询单条动态表单数据
     * 包含主表和子表数据
     *
     * @param formId 表单ID
     * @param dataId 数据ID
     * @param includeSubTables 是否包含子表数据
     * @return 动态数据VO
     */
    DynamicDataVO getDataById(String formId, String dataId, Boolean includeSubTables);

    /**
     * 分页查询动态表单数据
     * 支持复杂条件查询和连表查询
     *
     * @param formId 表单ID
     * @param queryDTO 查询条件DTO
     * @return 分页结果
     */
    IPage<DynamicDataVO> queryDataPage(String formId, DynamicDataQueryDTO queryDTO);

    /**
     * 统计表单数据总数
     *
     * @param formId 表单ID
     * @param queryConditions 查询条件（可选）
     * @return 总记录数
     */
    Long countData(String formId, Map<String, Object> queryConditions);

    /**
     * 批量删除动态表单数据
     *
     * @param formId 表单ID
     * @param dataIds 数据ID列表
     * @param operatorId 操作人ID
     * @return 删除成功的数量
     */
    int batchDeleteData(String formId, String[] dataIds, String operatorId);

    /**
     * 导出表单数据
     * 返回可导出的数据格式
     *
     * @param formId 表单ID
     * @param queryDTO 查询条件DTO
     * @return 导出数据Map
     */
    Map<String, Object> exportData(String formId, DynamicDataQueryDTO queryDTO);

    /**
     * 验证数据的有效性
     * 根据表单配置验证数据格式
     *
     * @param formId 表单ID
     * @param insertDTO 待验证的数据
     * @return 验证结果消息，null表示验证通过
     */
    String validateData(String formId, DynamicDataInsertDTO insertDTO);

    /**
     * 根据条件查询数据列表（不分页）
     * 用于级联查询等场景
     *
     * @param formId 表单ID
     * @param queryConditions 查询条件
     * @param limit 限制数量
     * @return 数据列表
     */
    java.util.List<DynamicDataVO> queryDataList(String formId, Map<String, Object> queryConditions, Integer limit);
} 