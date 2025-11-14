package com.sf.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.quality.model.dto.WaveRoleCreateDTO;
import com.sf.quality.model.dto.WaveRoleQueryDTO;
import com.sf.quality.model.dto.WaveRoleUpdateDTO;
import com.sf.quality.model.entity.BWaveRole;
import com.sf.quality.model.entity.RWaveModelUserRole;
import com.sf.quality.model.vo.BWaveRoleVO;
import com.sf.quality.service.IBWaveRoleService;
import com.sf.quality.service.IRWaveModelUserRoleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 角色定义管理控制器
 *
 * @author Wh
 * @since 2025-10-24
 */
@Slf4j
@RestController
@RequestMapping("/wave/role")
@RequiredArgsConstructor
@SatPermission(apiDesc = "角色定义管理控制器")
public class WaveRoleController {

    private final IBWaveRoleService bWaveRoleService;
    private final IRWaveModelUserRoleService rWaveModelUserRoleService;

    /**
     * 分页查询角色列表
     */
    @PostMapping("/page")
    @SatPermission(apiDesc = "分页查询角色列表")
    public CommonResponse<IPage<BWaveRoleVO>> page(@RequestBody @Valid WaveRoleQueryDTO queryDTO) {
        LambdaQueryWrapper<BWaveRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(queryDTO.getRoleName()), BWaveRole::getRoleName, queryDTO.getRoleName())
                .eq(BWaveRole::getDelFlag, false)
                .orderByDesc(BWaveRole::getCreateAt);

        IPage<BWaveRole> rolePage = bWaveRoleService.page(queryDTO, queryWrapper);
        
        // 转换为VO
        IPage<BWaveRoleVO> voPage = rolePage.convert(role -> {
            BWaveRoleVO vo = new BWaveRoleVO();
            BeanUtils.copyProperties(role, vo);
            return vo;
        });

        return CommonResponse.success(voPage);
    }

    /**
     * 获取所有角色列表
     */
    @PostMapping("/list")
    @SatPermission(apiDesc = "获取所有角色列表")
    public CommonResponse<List<BWaveRoleVO>> list(@RequestBody @Valid WaveRoleQueryDTO queryDTO) {
        LambdaQueryWrapper<BWaveRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.like(StringUtils.hasText(queryDTO.getRoleName()), BWaveRole::getRoleName, queryDTO.getRoleName())
                .eq(BWaveRole::getDelFlag, false)
                .orderByDesc(BWaveRole::getCreateAt);

        List<BWaveRole> roles = bWaveRoleService.list(queryWrapper);
        
        List<BWaveRoleVO> voList = roles.stream().map(role -> {
            BWaveRoleVO vo = new BWaveRoleVO();
            BeanUtils.copyProperties(role, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据ID查询角色详情
     */
    @PostMapping("/getById")
    @SatPermission(apiDesc = "根据ID查询角色详情")
    public CommonResponse<BWaveRoleVO> getById(@RequestParam Long id) {
        BWaveRole role = bWaveRoleService.getById(id);
        if (role == null || Boolean.TRUE.equals(role.getDelFlag())) {
            throw new InvalidParamException("角色不存在");
        }

        BWaveRoleVO vo = new BWaveRoleVO();
        BeanUtils.copyProperties(role, vo);

        return CommonResponse.success(vo);
    }

    /**
     * 新增角色
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "新增角色")
    public CommonResponse<Boolean> save(@Valid @RequestBody WaveRoleCreateDTO createDTO) {
        // 检查角色名称是否已存在
        LambdaQueryWrapper<BWaveRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveRole::getRoleName, createDTO.getRoleName())
                .eq(BWaveRole::getDelFlag, false);
        BWaveRole existingRole = bWaveRoleService.getOne(queryWrapper);
        if (existingRole != null) {
            throw new InvalidParamException("角色名称已存在");
        }

        BWaveRole role = new BWaveRole();
        BeanUtils.copyProperties(createDTO, role);
        role.setDelFlag(false);
        boolean result = bWaveRoleService.save(role);
        return CommonResponse.success(result);
    }

    /**
     * 更新角色
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新角色")
    public CommonResponse<Boolean> update(@Valid @RequestBody WaveRoleUpdateDTO updateDTO) {
        // 检查角色是否存在
        BWaveRole existingRole = bWaveRoleService.getById(updateDTO.getId());
        if (existingRole == null || Boolean.TRUE.equals(existingRole.getDelFlag())) {
            throw new InvalidParamException("角色不存在");
        }

        // 检查角色名称是否与其他记录重复
        LambdaQueryWrapper<BWaveRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveRole::getRoleName, updateDTO.getRoleName())
                .ne(BWaveRole::getId, updateDTO.getId())
                .eq(BWaveRole::getDelFlag, false);
        BWaveRole duplicateRole = bWaveRoleService.getOne(queryWrapper);
        if (duplicateRole != null) {
            throw new InvalidParamException("角色名称已存在");
        }

        BWaveRole role = new BWaveRole();
        BeanUtils.copyProperties(updateDTO, role);
        boolean result = bWaveRoleService.updateById(role);
        return CommonResponse.success(result);
    }

    /**
     * 删除角色（逻辑删除）
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除角色")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        BWaveRole role = bWaveRoleService.getById(id);
        if (role == null || Boolean.TRUE.equals(role.getDelFlag())) {
            throw new InvalidParamException("角色不存在");
        }

        // 检查是否被用户型号角色关联
        long modelUserRoleCount = rWaveModelUserRoleService.lambdaQuery()
                .eq(RWaveModelUserRole::getRoleId, id)
                .eq(RWaveModelUserRole::getDelFlag, false)
                .count();
        if (modelUserRoleCount > 0) {
            throw new InvalidParamException("该角色已被用户型号角色关联使用，无法删除");
        }

        role.setDelFlag(true);
        boolean result = bWaveRoleService.updateById(role);
        return CommonResponse.success(result);
    }

    /**
     * 批量删除角色（逻辑删除）
     */
    @PostMapping("/batchDelete")
    @SatPermission(apiDesc = "批量删除角色")
    public CommonResponse<Boolean> batchDelete(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new InvalidParamException("请选择要删除的记录");
        }

        List<BWaveRole> roles = bWaveRoleService.listByIds(ids);
        if (roles.isEmpty()) {
            throw new InvalidParamException("未找到要删除的记录");
        }

        // 检查是否所有记录都存在且未删除
        for (BWaveRole role : roles) {
            if (Boolean.TRUE.equals(role.getDelFlag())) {
                throw new InvalidParamException("存在已删除的记录，无法重复删除");
            }
        }

        // 检查是否被用户型号角色关联
        long modelUserRoleCount = rWaveModelUserRoleService.lambdaQuery()
                .in(RWaveModelUserRole::getRoleId, ids)
                .eq(RWaveModelUserRole::getDelFlag, false)
                .count();
        if (modelUserRoleCount > 0) {
            throw new InvalidParamException("存在角色已被用户型号角色关联使用，无法删除");
        }

        roles.forEach(role -> role.setDelFlag(true));
        boolean result = bWaveRoleService.updateBatchById(roles);
        return CommonResponse.success(result);
    }

    /**
     * 校验角色名称唯一性
     */
    @PostMapping("/checkRoleName")
    @SatPermission(apiDesc = "校验角色名称唯一性")
    public CommonResponse<Boolean> checkRoleName(@RequestParam String roleName, @RequestParam(required = false) Long excludeId) {
        LambdaQueryWrapper<BWaveRole> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveRole::getRoleName, roleName)
                .eq(BWaveRole::getDelFlag, false);
        if (excludeId != null) {
            queryWrapper.ne(BWaveRole::getId, excludeId);
        }
        
        BWaveRole existingRole = bWaveRoleService.getOne(queryWrapper);
        return CommonResponse.success(existingRole == null);
    }
}