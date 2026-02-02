package com.sf.form.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.sf.form.model.dto.DynamicDataQueryDTO;
import com.sf.form.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.vo.DynamicDataVO;
import com.sf.form.model.vo.DynamicInsertDataVo;

import java.util.List;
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
    DynamicInsertDataVo insertData(Long formId, DynamicDataInsertDTO insertDTO);

    /**
     * 更新动态表单数据
     * 支持主表和子表数据的同时更新
     *
     * @param formId 表单ID
     * @param dataId 数据ID
     * @param insertDTO 更新数据DTO
     * @return 是否更新成功
     */
    boolean updateData(Long formId, Long dataId, Long nodeId, DynamicDataInsertDTO insertDTO);

    /**
     * 逻辑删除动态表单数据
     * 同时删除主表和子表数据
     *
     * @param formId 表单ID
     * @param dataId 数据ID
     * @param operatorId 操作人ID
     * @return 是否删除成功
     */
    boolean deleteData(Long formId, Long dataId, Long operatorId, boolean commonUser, boolean whetherSystemOpt);

    /**
     * 根据ID查询单条动态表单数据
     * 包含主表和子表数据
     *
     * @param formId 表单ID
     * @param dataId 数据ID
     * @param includeSubTables 是否包含子表数据
     * @return 动态数据VO
     */
    DynamicDataVO getDataById(Long formId, Long dataId, Boolean includeSubTables);

    /**
     * 分页查询动态表单数据
     * 支持复杂条件查询和连表查询
     *
     * @param formId 表单ID
     * @param queryDTO 查询条件DTO
     * @return 分页结果
     */
    IPage<DynamicDataVO> queryDataPage(Long formId, DynamicDataQueryDTO queryDTO);

    /**
     * 统计表单数据总数
     *
     * @param formId 表单ID
     * @param queryConditions 查询条件（可选）
     * @param whetherUserData 是否查询用户数据
     * @return 总记录数
     */
    Long countData(Long formId, Map<String, Object> queryConditions, Boolean whetherUserData);

    /**
     * 批量删除动态表单数据
     *
     * @param formId 表单ID
     * @param dataIds 数据ID列表
     * @param operatorId 操作人ID
     * @return 删除成功的数量
     */
    int batchDeleteData(Long formId, Long[] dataIds, Long operatorId, boolean commonUser, boolean whetherSystemOpt);

    /**
     * 导出表单数据
     * 返回可导出的数据格式
     *
     * @param formId 表单ID
     * @param queryDTO 查询条件DTO
     * @return 导出数据Map
     */
    Map<String, Object> exportData(Long formId, DynamicDataQueryDTO queryDTO);

    /**
     * 验证数据的有效性
     * 根据表单配置验证数据格式
     *
     * @param formId 表单ID
     * @param insertDTO 待验证的数据
     * @return 验证结果消息，null表示验证通过
     */
    String validateData(Long formId, DynamicDataInsertDTO insertDTO);

    /**
     * 根据条件查询数据列表（不分页）
     * 用于级联查询等场景
     *
     * @param formId 表单ID
     * @param queryConditions 查询条件
     * @param limit 限制数量
     * @param whetherUserData 是否查询用户数据
     * @return 数据列表
     */
    java.util.List<DynamicDataVO> queryDataList(Long formId, Map<String, Object> queryConditions, Integer limit, Boolean whetherUserData);

    /**
     * 验证操作权限
     *
     * @param formId 表单ID
     * @param userId 用户ID
     */
    void validOptData(Long formId, Long userId);

    Map<String, Object> filterDeletedFieldData(Map<String, Object> originalData,
                                               DynamicFormConfigDTO formConfig,
                                               boolean isMainTable);

    Map<String, List<Map<String, Object>>> filterDeletedFieldSubData(
            Map<String, List<Map<String, Object>>> originalSubData,
            DynamicFormConfigDTO formConfig);

    DynamicFormConfigDTO parseFormConfig(String formConfigJson);

    /**
     * 导入表单数据
     * 从Excel文件导入表单数据
     *
     * @param formId 表单ID
     * @param file Excel文件
     * @param operatorId 操作人ID
     * @return 导入结果统计
     */
    Map<String, Object> importData(Long formId, org.springframework.web.multipart.MultipartFile file, Long operatorId);

    /**
     * 导出表单数据导入模板
     * 生成包含表头的空Excel模板，用于数据导入
     *
     * @param formId 表单ID
     * @return 模板数据Map，包含表头和表单名称
     */
    Map<String, Object> exportTemplate(Long formId);

    /**
     * 解析导入的Excel文件并返回主表数据
     * 仅解析Excel内容返回给前端，不执行实际的数据导入操作
     * 只返回第一条数据（主表），不处理子表、附件、自定义表格和图片
     *
     * @param formId 表单ID
     * @param file Excel文件
     * @return 主表数据Map，key为控件字段key，value为Excel中对应的值
     */
    Map<String, Object> parseImportData(Long formId, org.springframework.web.multipart.MultipartFile file);
} 