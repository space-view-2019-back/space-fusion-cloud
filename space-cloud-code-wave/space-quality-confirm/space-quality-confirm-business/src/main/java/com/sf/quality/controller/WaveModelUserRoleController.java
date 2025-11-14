package com.sf.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.quality.model.dto.WaveModelUserRoleCreateDTO;
import com.sf.quality.model.dto.WaveModelUserRoleQueryDTO;
import com.sf.quality.model.dto.WaveModelUserRoleUpdateDTO;
import com.sf.quality.model.entity.BWaveModel;
import com.sf.quality.model.entity.BWaveRole;
import com.sf.quality.model.entity.RWaveModelUserRole;
import com.sf.quality.model.vo.RWaveModelUserRoleVO;
import com.sf.quality.service.IRWaveModelUserRoleService;
import com.sf.quality.service.IBWaveModelService;
import com.sf.quality.service.IBWaveRoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.util.StringUtils;

/**
 * 用户型号角色关联管理控制器
 *
 * @author Wh
 * @since 2025-10-24
 */
@Slf4j
@RestController
@RequestMapping("/wave/model/user/role")
@RequiredArgsConstructor
@SatPermission(apiDesc = "用户型号角色关联管理控制器")
public class WaveModelUserRoleController {

    private final IRWaveModelUserRoleService rWaveModelUserRoleService;
    private final IBWaveModelService bWaveModelService;
    private final IBWaveRoleService bWaveRoleService;

    /**
     * 分页查询用户型号角色关联列表
     */
    @PostMapping("/page")
    @SatPermission(apiDesc = "分页查询用户型号角色关联列表")
    public CommonResponse<IPage<RWaveModelUserRoleVO>> page(@RequestBody @Valid WaveModelUserRoleQueryDTO queryDTO) {
        LambdaQueryWrapper<RWaveModelUserRole> queryWrapper = new LambdaQueryWrapper<>();

        // 模糊条件：modelName、roleName => 先转成ID集合再 in 过滤
        // modelName -> modelIds
        if (StringUtils.hasText(queryDTO.getModelName())) {
            List<BWaveModel> matchedModels = bWaveModelService.lambdaQuery()
                    .like(BWaveModel::getModelName, queryDTO.getModelName())
                    .eq(BWaveModel::getDelFlag, false)
                    .list();
            Set<Long> modelIdsByName = matchedModels.stream().map(BWaveModel::getId).collect(Collectors.toSet());
            if (modelIdsByName.isEmpty()) {
                IPage<RWaveModelUserRole> empty = rWaveModelUserRoleService.page(queryDTO, new LambdaQueryWrapper<RWaveModelUserRole>().eq(RWaveModelUserRole::getId, -1L));
                IPage<RWaveModelUserRoleVO> voEmpty = empty.convert(userRole -> {
                    RWaveModelUserRoleVO vo = new RWaveModelUserRoleVO();
                    BeanUtils.copyProperties(userRole, vo);
                    return vo;
                });
                return CommonResponse.success(voEmpty);
            }
            queryWrapper.in(RWaveModelUserRole::getModelId, modelIdsByName);
        }

        // roleName -> roleIds
        if (StringUtils.hasText(queryDTO.getRoleName())) {
            List<BWaveRole> matchedRoles = bWaveRoleService.lambdaQuery()
                    .like(BWaveRole::getRoleName, queryDTO.getRoleName())
                    .eq(BWaveRole::getDelFlag, false)
                    .list();
            Set<Long> roleIdsByName = matchedRoles.stream().map(BWaveRole::getId).collect(Collectors.toSet());
            if (roleIdsByName.isEmpty()) {
                IPage<RWaveModelUserRole> empty = rWaveModelUserRoleService.page(queryDTO, new LambdaQueryWrapper<RWaveModelUserRole>().eq(RWaveModelUserRole::getId, -1L));
                IPage<RWaveModelUserRoleVO> voEmpty = empty.convert(userRole -> {
                    RWaveModelUserRoleVO vo = new RWaveModelUserRoleVO();
                    BeanUtils.copyProperties(userRole, vo);
                    return vo;
                });
                return CommonResponse.success(voEmpty);
            }
            queryWrapper.in(RWaveModelUserRole::getRoleId, roleIdsByName);
        }
        queryWrapper.eq(queryDTO.getUserId() != null, RWaveModelUserRole::getUserId, queryDTO.getUserId())
                .eq(queryDTO.getModelId() != null, RWaveModelUserRole::getModelId, queryDTO.getModelId())
                .eq(queryDTO.getRoleId() != null, RWaveModelUserRole::getRoleId, queryDTO.getRoleId())
                .eq(RWaveModelUserRole::getDelFlag, false)
                .orderByDesc(RWaveModelUserRole::getCreateAt);

        IPage<RWaveModelUserRole> userRolePage = rWaveModelUserRoleService.page(queryDTO, queryWrapper);

        // 预取扩展字段：型号名称、角色名称
        Set<Long> modelIds = userRolePage.getRecords().stream().map(RWaveModelUserRole::getModelId).collect(Collectors.toSet());
        Set<Long> roleIds = userRolePage.getRecords().stream().map(RWaveModelUserRole::getRoleId).collect(Collectors.toSet());

        Map<Long, String> modelIdToName = modelIds.isEmpty()
                ? Map.of()
                : bWaveModelService.lambdaQuery()
                .in(BWaveModel::getId, modelIds)
                .eq(BWaveModel::getDelFlag, false)
                .list()
                .stream()
                .collect(Collectors.toMap(BWaveModel::getId, BWaveModel::getModelName));

        Map<Long, String> roleIdToName = roleIds.isEmpty()
                ? Map.of()
                : bWaveRoleService.lambdaQuery()
                .in(BWaveRole::getId, roleIds)
                .eq(BWaveRole::getDelFlag, false)
                .list()
                .stream()
                .collect(Collectors.toMap(BWaveRole::getId, BWaveRole::getRoleName));

        // 转换为VO
        IPage<RWaveModelUserRoleVO> voPage = userRolePage.convert(userRole -> {
            RWaveModelUserRoleVO vo = new RWaveModelUserRoleVO();
            BeanUtils.copyProperties(userRole, vo);
            vo.setModelName(modelIdToName.get(userRole.getModelId()));
            vo.setRoleName(roleIdToName.get(userRole.getRoleId()));
            return vo;
        });

        return CommonResponse.success(voPage);
    }

    /**
     * 根据用户ID查询用户型号角色关联列表
     */
    @PostMapping("/listByUserId")
    @SatPermission(apiDesc = "根据用户ID查询用户型号角色关联列表")
    public CommonResponse<List<RWaveModelUserRoleVO>> listByUserId(@RequestParam Long userId) {
        LambdaQueryWrapper<RWaveModelUserRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelUserRole::getUserId, userId)
                .eq(RWaveModelUserRole::getDelFlag, false)
                .orderByDesc(RWaveModelUserRole::getCreateAt);

        List<RWaveModelUserRole> userRoles = rWaveModelUserRoleService.list(queryWrapper);
        
        List<RWaveModelUserRoleVO> voList = userRoles.stream().map(userRole -> {
            RWaveModelUserRoleVO vo = new RWaveModelUserRoleVO();
            BeanUtils.copyProperties(userRole, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据型号ID查询用户型号角色关联列表
     */
    @PostMapping("/listByModelId")
    @SatPermission(apiDesc = "根据型号ID查询用户型号角色关联列表")
    public CommonResponse<List<RWaveModelUserRoleVO>> listByModelId(@RequestParam Long modelId) {
        LambdaQueryWrapper<RWaveModelUserRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelUserRole::getModelId, modelId)
                .eq(RWaveModelUserRole::getDelFlag, false)
                .orderByDesc(RWaveModelUserRole::getCreateAt);

        List<RWaveModelUserRole> userRoles = rWaveModelUserRoleService.list(queryWrapper);
        
        List<RWaveModelUserRoleVO> voList = userRoles.stream().map(userRole -> {
            RWaveModelUserRoleVO vo = new RWaveModelUserRoleVO();
            BeanUtils.copyProperties(userRole, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据ID查询用户型号角色关联详情
     */
    @PostMapping("/getById")
    @SatPermission(apiDesc = "根据ID查询用户型号角色关联详情")
    public CommonResponse<RWaveModelUserRoleVO> getById(@RequestParam Long id) {
        RWaveModelUserRole userRole = rWaveModelUserRoleService.getById(id);
        if (userRole == null || Boolean.TRUE.equals(userRole.getDelFlag())) {
            throw new InvalidParamException("用户型号角色关联不存在");
        }

        RWaveModelUserRoleVO vo = new RWaveModelUserRoleVO();
        BeanUtils.copyProperties(userRole, vo);

        return CommonResponse.success(vo);
    }

    /**
     * 新增用户型号角色关联
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "新增用户型号角色关联")
    public CommonResponse<Boolean> save(@Valid @RequestBody WaveModelUserRoleCreateDTO createDTO) {
        // 检查用户是否存在
        // 这里需要调用用户服务检查用户是否存在
        // 检查型号是否存在
        // 检查角色是否存在
        // 检查关联是否已存在
        LambdaQueryWrapper<RWaveModelUserRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelUserRole::getUserId, createDTO.getUserId())
                .eq(RWaveModelUserRole::getModelId, createDTO.getModelId())
                .eq(RWaveModelUserRole::getRoleId, createDTO.getRoleId())
                .eq(RWaveModelUserRole::getDelFlag, false);
        RWaveModelUserRole existingUserRole = rWaveModelUserRoleService.getOne(queryWrapper);
        if (existingUserRole != null) {
            throw new InvalidParamException("用户型号角色关联已存在");
        }

        RWaveModelUserRole userRole = new RWaveModelUserRole();
        BeanUtils.copyProperties(createDTO, userRole);
        userRole.setDelFlag(false);
        boolean result = rWaveModelUserRoleService.save(userRole);
        return CommonResponse.success(result);
    }

    /**
     * 更新用户型号角色关联
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新用户型号角色关联")
    public CommonResponse<Boolean> update(@Valid @RequestBody WaveModelUserRoleUpdateDTO updateDTO) {
        // 检查用户型号角色关联是否存在
        RWaveModelUserRole existingUserRole = rWaveModelUserRoleService.getById(updateDTO.getId());
        if (existingUserRole == null || Boolean.TRUE.equals(existingUserRole.getDelFlag())) {
            throw new InvalidParamException("用户型号角色关联不存在");
        }

        // 检查关联是否与其他记录重复
        LambdaQueryWrapper<RWaveModelUserRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelUserRole::getUserId, updateDTO.getUserId())
                .eq(RWaveModelUserRole::getModelId, updateDTO.getModelId())
                .eq(RWaveModelUserRole::getRoleId, updateDTO.getRoleId())
                .ne(RWaveModelUserRole::getId, updateDTO.getId())
                .eq(RWaveModelUserRole::getDelFlag, false);
        RWaveModelUserRole duplicateUserRole = rWaveModelUserRoleService.getOne(queryWrapper);
        if (duplicateUserRole != null) {
            throw new InvalidParamException("用户型号角色关联已存在");
        }

        RWaveModelUserRole userRole = new RWaveModelUserRole();
        BeanUtils.copyProperties(updateDTO, userRole);
        boolean result = rWaveModelUserRoleService.updateById(userRole);
        return CommonResponse.success(result);
    }

    /**
     * 删除用户型号角色关联（逻辑删除）
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除用户型号角色关联")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        RWaveModelUserRole userRole = rWaveModelUserRoleService.getById(id);
        if (userRole == null || Boolean.TRUE.equals(userRole.getDelFlag())) {
            throw new InvalidParamException("用户型号角色关联不存在");
        }

        userRole.setDelFlag(true);
        boolean result = rWaveModelUserRoleService.updateById(userRole);
        return CommonResponse.success(result);
    }

    /**
     * 批量删除用户型号角色关联（逻辑删除）
     */
    @PostMapping("/batchDelete")
    @SatPermission(apiDesc = "批量删除用户型号角色关联")
    public CommonResponse<Boolean> batchDelete(@RequestBody List<Long> ids) {
        List<RWaveModelUserRole> userRoles = rWaveModelUserRoleService.listByIds(ids);
        if (userRoles.isEmpty()) {
            throw new InvalidParamException("用户型号角色关联不存在");
        }

        userRoles.forEach(userRole -> userRole.setDelFlag(true));
        boolean result = rWaveModelUserRoleService.updateBatchById(userRoles);
        return CommonResponse.success(result);
    }
}