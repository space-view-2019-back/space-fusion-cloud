package com.sf.schedule.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.schedule.model.dto.CreateDynamicFormGroupDTO;
import com.sf.schedule.model.dto.DynamicFormGroupDeleteDTO;
import com.sf.schedule.model.dto.DynamicFormGroupDetailDTO;
import com.sf.schedule.model.dto.DynamicFormGroupNameCheckDTO;
import com.sf.schedule.model.dto.DynamicFormGroupPageDTO;
import com.sf.schedule.model.dto.DynamicFormGroupSortReorderDTO;
import com.sf.schedule.model.dto.QueryGroupWithFormsDTO;
import com.sf.schedule.model.dto.UpdateDynamicFormGroupDTO;
import com.sf.schedule.model.vo.DynamicFormGroupVO;
import com.sf.schedule.model.vo.DynamicFormGroupWithFormsVO;
import com.sf.schedule.service.DynamicFormGroupService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;

/**
 * 动态表单分组控制器
 * 提供表单分组的增删改查功能
 */
@Slf4j
@RestController
@RequestMapping("/dynamic-form-group")
@SatPermission(apiDesc = "动态表单分组管理", satellite = false)
@RequiredArgsConstructor
public class DynamicFormGroupController {

    private final DynamicFormGroupService dynamicFormGroupService;

    /**
     * 创建动态表单分组
     * 
     * @param dto 创建分组DTO
     * @return 创建结果
     */
    @PostMapping("/create")
    @SatPermission(apiDesc = "创建动态表单分组", satellite = false)
    public CommonResponse<Long> createDynamicFormGroup(@Valid @RequestBody CreateDynamicFormGroupDTO dto) {
        try {
            log.info("创建动态表单分组，分组名称：{}", dto.getGroupName());
            Long groupId = dynamicFormGroupService.createDynamicFormGroup(dto);
            return CommonResponse.success(groupId);
        } catch (Exception e) {
            log.error("创建动态表单分组失败", e);
            return CommonResponse.error("创建分组失败：" + e.getMessage());
        }
    }

    /**
     * 更新动态表单分组
     * 
     * @param dto 更新分组DTO
     * @return 更新结果
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新动态表单分组", satellite = false)
    public CommonResponse<Boolean> updateDynamicFormGroup(@Valid @RequestBody UpdateDynamicFormGroupDTO dto) {
        try {
            log.info("更新动态表单分组，分组ID：{}", dto.getId());
            boolean success = dynamicFormGroupService.updateDynamicFormGroup(dto);
            return CommonResponse.success(success);
        } catch (Exception e) {
            log.error("更新动态表单分组失败", e);
            return CommonResponse.error("更新分组失败：" + e.getMessage());
        }
    }

    /**
     * 分页查询动态表单分组列表
     * 
     * @param dto 分页查询DTO
     * @return 分页结果
     */
    @PostMapping("/list")
    @SatPermission(apiDesc = "分页查询动态表单分组列表", satellite = false)
    public CommonResponse<IPage<DynamicFormGroupVO>> getDynamicFormGroupList(@Valid @RequestBody DynamicFormGroupPageDTO dto) {
        try {
            log.info("分页查询动态表单分组列表，页码：{}，页大小：{}", dto.getPageNum(), dto.getPageSize());
            IPage<DynamicFormGroupVO> result = dynamicFormGroupService.getDynamicFormGroupList(dto);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("分页查询动态表单分组列表失败", e);
            return CommonResponse.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 根据ID查询动态表单分组详情
     * 
     * @param dto 查询DTO
     * @return 分组详情
     */
    @PostMapping("/detail")
    @SatPermission(apiDesc = "查询动态表单分组详情", satellite = false)
    public CommonResponse<DynamicFormGroupVO> getDynamicFormGroupDetail(@Valid @RequestBody DynamicFormGroupDetailDTO dto) {
        try {
            log.info("查询动态表单分组详情，分组ID：{}", dto.getId());
            DynamicFormGroupVO group = dynamicFormGroupService.getDynamicFormGroupDetail(dto.getId());
            if (group == null) {
                return CommonResponse.error("分组不存在");
            }
            return CommonResponse.success(group);
        } catch (Exception e) {
            log.error("查询动态表单分组详情失败", e);
            return CommonResponse.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 删除动态表单分组（逻辑删除）
     * 
     * @param dto 删除DTO
     * @return 删除结果
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除动态表单分组", satellite = false)
    public CommonResponse<Boolean> deleteDynamicFormGroup(@Valid @RequestBody DynamicFormGroupDeleteDTO dto) {
        try {
            log.info("删除动态表单分组，分组ID：{}", dto.getId());
            boolean success = dynamicFormGroupService.deleteDynamicFormGroup(dto.getId());
            return CommonResponse.success(success);
        } catch (Exception e) {
            log.error("删除动态表单分组失败", e);
            return CommonResponse.error("删除分组失败：" + e.getMessage());
        }
    }

    /**
     * 获取所有动态表单分组列表（不分页）
     * 
     * @return 所有分组列表
     */
    @PostMapping("/all")
    @SatPermission(apiDesc = "获取所有动态表单分组列表", satellite = false)
    public CommonResponse<List<DynamicFormGroupVO>> getAllDynamicFormGroups() {
        try {
            log.info("获取所有动态表单分组列表");
            List<DynamicFormGroupVO> groups = dynamicFormGroupService.getAllDynamicFormGroups();
            return CommonResponse.success(groups);
        } catch (Exception e) {
            log.error("获取所有动态表单分组列表失败", e);
            return CommonResponse.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 检查分组名称是否存在
     * 
     * @param dto 检查DTO
     * @return 检查结果
     */
    @PostMapping("/check-name")
    @SatPermission(apiDesc = "检查分组名称是否存在", satellite = false)
    public CommonResponse<Boolean> checkGroupNameExists(@Valid @RequestBody DynamicFormGroupNameCheckDTO dto) {
        try {
            log.info("检查分组名称是否存在，分组名称：{}", dto.getGroupName());
            boolean exists = dynamicFormGroupService.checkGroupNameExists(dto.getGroupName(), dto.getExcludeId());
            return CommonResponse.success(exists);
        } catch (Exception e) {
            log.error("检查分组名称是否存在失败", e);
            return CommonResponse.error("检查失败：" + e.getMessage());
        }
    }

    /**
     * 根据系统ID查询分组及对应的表单列表
     * 
     * @param dto 查询DTO，包含系统ID
     * @return 分组及表单列表
     */
    @PostMapping("/groups-with-forms")
    @SatPermission(apiDesc = "根据系统ID查询分组及表单列表", satellite = false)
    public CommonResponse<List<DynamicFormGroupWithFormsVO>> getGroupsWithFormsBySystemId(@Valid @RequestBody QueryGroupWithFormsDTO dto) {
        try {
            log.info("根据系统ID查询分组及表单列表，系统ID：{}", dto.getSystemId());
            List<DynamicFormGroupWithFormsVO> result = dynamicFormGroupService.getGroupsWithFormsBySystemId(dto);
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("根据系统ID查询分组及表单列表失败", e);
            return CommonResponse.error("查询失败：" + e.getMessage());
        }
    }

    /**
     * 顺序重排
     */
    @PostMapping("/sortReorder")
    @SatPermission(apiDesc = "顺序重排", satellite = false)
    public CommonResponse<?> sortReorder(@Valid @RequestBody List<DynamicFormGroupSortReorderDTO> dtoList) {
        dynamicFormGroupService.sortReorder(dtoList);
        return CommonResponse.success();
    }
}
