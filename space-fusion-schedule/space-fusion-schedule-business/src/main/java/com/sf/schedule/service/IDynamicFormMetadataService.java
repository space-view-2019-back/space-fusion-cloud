package com.sf.schedule.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.vo.wave.SfWaveResourceInitiatorPermissionVo;
import com.sf.core.model.vo.wave.SfWaveResourceVo;
import com.sf.schedule.model.dto.DynamicFormConfigDTO;
import com.sf.form.model.dto.SimpleGetFormInfoListDTO;
import com.sf.schedule.model.entity.DynamicFormMetadata;
import com.sf.form.model.enums.FormStatusEnum;
import com.sf.schedule.model.vo.DynamicFormMetadataListVO;
import com.sf.schedule.model.vo.DynamicFormMetadataVO;
import com.sf.form.model.vo.SimpleDynamicFormMetadataVO;

import java.util.List;

/**
 * 动态表单元数据Service接口
 * 定义动态表单元数据的业务逻辑方法
 *
 * @author CodeWave
 * @since 2024-01-01
 */
public interface IDynamicFormMetadataService extends IService<DynamicFormMetadata> {

    /**
     * 创建动态表单
     * 根据控件配置生成表单元数据并创建对应的数据库表
     *
     * @param configDTO 表单配置DTO
     * @return 表单元数据VO
     */
    DynamicFormMetadataVO createDynamicForm(DynamicFormConfigDTO configDTO);

    /**
     * 更新动态表单
     * 更新表单配置并同步修改数据库表结构
     *
     * @param id 表单ID
     * @param configDTO 表单配置DTO
     * @return 表单元数据VO
     */
    DynamicFormMetadataVO updateDynamicForm(Long id, DynamicFormConfigDTO configDTO);

    /**
     * 分页查询表单元数据
     *
     * @param pageNum 页码
     * @param pageSize 页大小
     * @param formName 表单名称（模糊查询）
     * @param formStatus 表单状态
     * @return 分页结果
     */
    IPage<DynamicFormMetadataListVO> queryFormMetadataPage(Integer pageNum, Integer pageSize, Long systemId , String formName, Integer formStatus);

    /**
     * 根据ID查询表单元数据
     *
     * @param id 表单ID
     * @return 表单元数据VO
     */
    DynamicFormMetadataVO getFormMetadataById(Long id);

    /**
     * 删除动态表单
     * 逻辑删除表单元数据并删除对应的数据库表
     *
     * @param id 表单ID
     * @return 是否成功
     */
    boolean deleteDynamicForm(Long id);

    /**
     * 发布表单
     * 将表单状态设置为已发布
     *
     * @param id 表单ID
     * @return 是否成功
     */
    boolean publishForm(Long id);

    /**
     * 禁用表单
     * 将表单状态设置为已禁用
     *
     * @param id 表单ID
     * @return 是否成功
     */
    boolean disableForm(Long id);

    /**
     * 检查表单名称是否存在
     *
     * @param formName 表单名称
     * @param excludeId 排除的ID（用于更新时检查）
     * @return 是否存在
     */
    boolean checkFormNameExists(String formName, Long excludeId);

    /**
     * 生成唯一的主表名称
     *
     * @return 主表名称
     */
    String generateUniqueMainTableName();

    /**
     * 根据主表名称查询表单
     *
     * @param mainTableName 主表名称
     * @return 表单元数据VO
     */
    DynamicFormMetadataVO getFormByMainTableName(String mainTableName);

    /**
     * 统计表单数量
     *
     * @param formStatus 表单状态（可选）
     * @return 统计数量
     */
    Long countFormsByStatus(FormStatusEnum formStatus);

    /**
     * 检查子表名称是否存在
     *
     * @param subTableName 子表名称
     * @return 是否存在
     */
    boolean checkSubTableNameExists(String subTableName);

    /**
     * 生成新的子表名称
     *
     * @return 新的子表名称
     */
    String generateNewSubTableName();

    List<SfWaveResourceVo> findAllMenuResource();

    List<SfWaveResourceInitiatorPermissionVo> findAllMenuResourceInitPerm();

    List<SimpleDynamicFormMetadataVO> getFormInfoList(SimpleGetFormInfoListDTO dto);
}