package com.sf.schedule.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.schedule.model.dto.CreateDynamicFormGroupDTO;
import com.sf.schedule.model.dto.DynamicFormGroupPageDTO;
import com.sf.schedule.model.dto.DynamicFormGroupSortReorderDTO;
import com.sf.schedule.model.dto.QueryGroupWithFormsDTO;
import com.sf.schedule.model.dto.UpdateDynamicFormGroupDTO;
import com.sf.schedule.model.vo.DynamicFormGroupVO;
import com.sf.schedule.model.vo.DynamicFormGroupWithFormsVO;

import java.util.List;

/**
 * 动态表单分组Service接口
 * 提供表单分组的业务逻辑方法
 *
 * @author CodeWave
 * @since 2024-01-01
 */
public interface DynamicFormGroupService {

    /**
     * 创建动态表单分组
     *
     * @param dto 创建分组DTO
     * @return 分组ID
     */
    Long createDynamicFormGroup(CreateDynamicFormGroupDTO dto);

    /**
     * 更新动态表单分组
     *
     * @param dto 更新分组DTO
     * @return 是否成功
     */
    boolean updateDynamicFormGroup(UpdateDynamicFormGroupDTO dto);

    /**
     * 分页查询动态表单分组列表
     *
     * @param dto 分页查询DTO
     * @return 分页结果
     */
    IPage<DynamicFormGroupVO> getDynamicFormGroupList(DynamicFormGroupPageDTO dto);

    /**
     * 根据ID查询动态表单分组详情
     *
     * @param id 分组ID
     * @return 分组详情
     */
    DynamicFormGroupVO getDynamicFormGroupDetail(Long id);

    /**
     * 删除动态表单分组（逻辑删除）
     *
     * @param id 分组ID
     * @return 是否成功
     */
    boolean deleteDynamicFormGroup(Long id);

    /**
     * 获取所有动态表单分组列表（不分页）
     *
     * @return 所有分组列表
     */
    List<DynamicFormGroupVO> getAllDynamicFormGroups();

    /**
     * 检查分组名称是否存在
     *
     * @param groupName 分组名称
     * @param excludeId 排除的ID（用于更新时检查）
     * @return 是否存在
     */
    boolean checkGroupNameExists(String groupName, Long excludeId);

    /**
     * 根据系统ID查询分组及对应的表单列表
     *
     * @param dto 查询DTO，包含系统ID
     * @return 分组及表单列表
     */
    List<DynamicFormGroupWithFormsVO> getGroupsWithFormsBySystemId(QueryGroupWithFormsDTO dto);

    void sortReorder(List<DynamicFormGroupSortReorderDTO> dtoList);
}
