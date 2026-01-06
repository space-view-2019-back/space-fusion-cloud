package com.sf.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.quality.dao.mapper.RWaveModelRoleUserMapper;
import com.sf.quality.model.entity.RWaveModelRole;
import com.sf.quality.model.entity.RWaveModelRoleUser;
import com.sf.quality.service.IRWaveModelRoleService;
import com.sf.quality.service.IRWaveModelRoleUserService;
import com.sf.quality.model.dto.WaveModelRoleCreateDTO;
import com.sf.quality.model.dto.WaveModelRoleDictQueryDTO;
import com.sf.quality.model.dto.WaveModelRoleQueryDTO;
import com.sf.quality.model.dto.WaveModelRoleUpdateDTO;
import com.sf.quality.model.entity.BWaveModel;
import com.sf.quality.model.entity.BWaveRole;
import com.sf.quality.model.vo.RWaveModelRoleVO;
import com.sf.quality.model.vo.WaveModelRoleDictVO;
import com.sf.quality.model.vo.WaveModelRoleUserDictVO;
import com.sf.quality.service.IBWaveModelService;
import com.sf.quality.service.IBWaveRoleService;
import com.sf.quality.service.feign.SpaceFusionBasicFeignService;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 型号绑定角色管理控制器
 *
 * @author Wh
 * @since 2025-11-25
 */
@Slf4j
@RestController
@RequestMapping("/wave/model/role")
@RequiredArgsConstructor
@SatPermission(apiDesc = "型号绑定角色管理控制器")
public class WaveModelRoleController {

    private final IRWaveModelRoleService rWaveModelRoleService;
    private final IBWaveModelService bWaveModelService;
    private final IBWaveRoleService bWaveRoleService;
    private final RWaveModelRoleUserMapper rWaveModelRoleUserMapper;
    private final IRWaveModelRoleUserService rWaveModelRoleUserService;
    private final SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    /**
     * 分页查询型号绑定角色列表
     */
    @PostMapping("/page")
    @SatPermission(apiDesc = "分页查询型号绑定角色列表")
    public CommonResponse<IPage<RWaveModelRoleVO>> page(@RequestBody @Valid WaveModelRoleQueryDTO queryDTO) {
        LambdaQueryWrapper<RWaveModelRole> queryWrapper = new LambdaQueryWrapper<>();

        // 模糊条件：modelName => 先转成ID集合再 in 过滤
        if (StringUtils.hasText(queryDTO.getModelName())) {
            List<BWaveModel> matchedModels = bWaveModelService.lambdaQuery()
                    .like(BWaveModel::getModelName, queryDTO.getModelName())
                    .eq(BWaveModel::getDelFlag, false)
                    .list();
            Set<Long> modelIdsByName = matchedModels.stream().map(BWaveModel::getId).collect(Collectors.toSet());
            if (modelIdsByName.isEmpty()) {
                IPage<RWaveModelRole> empty = rWaveModelRoleService.page(queryDTO, new LambdaQueryWrapper<RWaveModelRole>().eq(RWaveModelRole::getId, -1L));
                IPage<RWaveModelRoleVO> voEmpty = empty.convert(modelRole -> {
                    RWaveModelRoleVO vo = new RWaveModelRoleVO();
                    BeanUtils.copyProperties(modelRole, vo);
                    return vo;
                });
                return CommonResponse.success(voEmpty);
            }
            queryWrapper.in(RWaveModelRole::getModelId, modelIdsByName);
        }

        // roleName -> roleIds
        if (StringUtils.hasText(queryDTO.getRoleName())) {
            List<BWaveRole> matchedRoles = bWaveRoleService.lambdaQuery()
                    .like(BWaveRole::getRoleName, queryDTO.getRoleName())
                    .eq(BWaveRole::getDelFlag, false)
                    .list();
            Set<Long> roleIdsByName = matchedRoles.stream().map(BWaveRole::getId).collect(Collectors.toSet());
            if (roleIdsByName.isEmpty()) {
                IPage<RWaveModelRole> empty = rWaveModelRoleService.page(queryDTO, new LambdaQueryWrapper<RWaveModelRole>().eq(RWaveModelRole::getId, -1L));
                IPage<RWaveModelRoleVO> voEmpty = empty.convert(modelRole -> {
                    RWaveModelRoleVO vo = new RWaveModelRoleVO();
                    BeanUtils.copyProperties(modelRole, vo);
                    return vo;
                });
                return CommonResponse.success(voEmpty);
            }
            queryWrapper.in(RWaveModelRole::getRoleId, roleIdsByName);
        }
        
        queryWrapper.eq(queryDTO.getModelId() != null, RWaveModelRole::getModelId, queryDTO.getModelId())
                .eq(queryDTO.getRoleId() != null, RWaveModelRole::getRoleId, queryDTO.getRoleId())
                .eq(RWaveModelRole::getDelFlag, false)
                .orderByDesc(RWaveModelRole::getCreateAt);

        IPage<RWaveModelRole> modelRolePage = rWaveModelRoleService.page(queryDTO, queryWrapper);

        // 预取扩展字段：型号名称、角色名称
        Set<Long> modelIds = modelRolePage.getRecords().stream().map(RWaveModelRole::getModelId).collect(Collectors.toSet());
        Set<Long> roleIds = modelRolePage.getRecords().stream().map(RWaveModelRole::getRoleId).collect(Collectors.toSet());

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
        IPage<RWaveModelRoleVO> voPage = modelRolePage.convert(modelRole -> {
            RWaveModelRoleVO vo = new RWaveModelRoleVO();
            BeanUtils.copyProperties(modelRole, vo);
            vo.setModelName(modelIdToName.get(modelRole.getModelId()));
            vo.setRoleName(roleIdToName.get(modelRole.getRoleId()));
            return vo;
        });

        return CommonResponse.success(voPage);
    }

    /**
     * 根据型号ID查询型号绑定角色列表
     */
    @PostMapping("/listByModelId")
    @SatPermission(apiDesc = "根据型号ID查询型号绑定角色列表")
    public CommonResponse<List<RWaveModelRoleVO>> listByModelId(@RequestParam Long modelId) {
        List<RWaveModelRole> modelRoles = rWaveModelRoleService.lambdaQuery()
                .eq(RWaveModelRole::getModelId, modelId)
                .eq(RWaveModelRole::getDelFlag, false)
                .orderByDesc(RWaveModelRole::getCreateAt)
                .list();
        
        List<RWaveModelRoleVO> voList = modelRoles.stream().map(modelRole -> {
            RWaveModelRoleVO vo = new RWaveModelRoleVO();
            BeanUtils.copyProperties(modelRole, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据角色ID查询型号绑定角色列表
     */
    @PostMapping("/listByRoleId")
    @SatPermission(apiDesc = "根据角色ID查询型号绑定角色列表")
    public CommonResponse<List<RWaveModelRoleVO>> listByRoleId(@RequestParam Long roleId) {
        List<RWaveModelRole> modelRoles = rWaveModelRoleService.lambdaQuery()
                .eq(RWaveModelRole::getRoleId, roleId)
                .eq(RWaveModelRole::getDelFlag, false)
                .orderByDesc(RWaveModelRole::getCreateAt)
                .list();
        
        List<RWaveModelRoleVO> voList = modelRoles.stream().map(modelRole -> {
            RWaveModelRoleVO vo = new RWaveModelRoleVO();
            BeanUtils.copyProperties(modelRole, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据ID查询型号绑定角色详情
     */
    @PostMapping("/getById")
    @SatPermission(apiDesc = "根据ID查询型号绑定角色详情")
    public CommonResponse<RWaveModelRoleVO> getById(@RequestParam Long id) {
        RWaveModelRole modelRole = rWaveModelRoleService.getById(id);
        if (modelRole == null || Boolean.TRUE.equals(modelRole.getDelFlag())) {
            throw new InvalidParamException("型号绑定角色不存在");
        }

        RWaveModelRoleVO vo = new RWaveModelRoleVO();
        BeanUtils.copyProperties(modelRole, vo);

        return CommonResponse.success(vo);
    }

    /**
     * 新增型号绑定角色
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "新增型号绑定角色")
    public CommonResponse<Boolean> save(@Valid @RequestBody WaveModelRoleCreateDTO createDTO) {
        // 检查型号是否存在
        BWaveModel model = bWaveModelService.lambdaQuery()
                .eq(BWaveModel::getId, createDTO.getModelId())
                .eq(BWaveModel::getDelFlag, false)
                .one();
        if (model == null) {
            throw new InvalidParamException("型号不存在");
        }

        // 检查角色是否存在
        BWaveRole role = bWaveRoleService.lambdaQuery()
                .eq(BWaveRole::getId, createDTO.getRoleId())
                .eq(BWaveRole::getDelFlag, false)
                .one();
        if (role == null) {
            throw new InvalidParamException("角色不存在");
        }

        // 检查关联是否已存在
        RWaveModelRole existingModelRole = rWaveModelRoleService.lambdaQuery()
                .eq(RWaveModelRole::getModelId, createDTO.getModelId())
                .eq(RWaveModelRole::getRoleId, createDTO.getRoleId())
                .eq(RWaveModelRole::getDelFlag, false)
                .one();
        if (existingModelRole != null) {
            throw new InvalidParamException("型号绑定角色关联已存在");
        }

        RWaveModelRole modelRole = new RWaveModelRole();
        BeanUtils.copyProperties(createDTO, modelRole);
        modelRole.setDelFlag(false);
        boolean result = rWaveModelRoleService.save(modelRole);
        return CommonResponse.success(result);
    }

    /**
     * 更新型号绑定角色
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新型号绑定角色")
    public CommonResponse<Boolean> update(@Valid @RequestBody WaveModelRoleUpdateDTO updateDTO) {
        // 检查型号绑定角色是否存在
        RWaveModelRole existingModelRole = rWaveModelRoleService.getById(updateDTO.getId());
        if (existingModelRole == null || Boolean.TRUE.equals(existingModelRole.getDelFlag())) {
            throw new InvalidParamException("型号绑定角色不存在");
        }

        // 检查型号是否存在
        BWaveModel model = bWaveModelService.lambdaQuery()
                .eq(BWaveModel::getId, updateDTO.getModelId())
                .eq(BWaveModel::getDelFlag, false)
                .one();
        if (model == null) {
            throw new InvalidParamException("型号不存在");
        }

        // 检查角色是否存在
        BWaveRole role = bWaveRoleService.lambdaQuery()
                .eq(BWaveRole::getId, updateDTO.getRoleId())
                .eq(BWaveRole::getDelFlag, false)
                .one();
        if (role == null) {
            throw new InvalidParamException("角色不存在");
        }

        // 检查关联是否与其他记录重复
        RWaveModelRole duplicateModelRole = rWaveModelRoleService.lambdaQuery()
                .eq(RWaveModelRole::getModelId, updateDTO.getModelId())
                .eq(RWaveModelRole::getRoleId, updateDTO.getRoleId())
                .ne(RWaveModelRole::getId, updateDTO.getId())
                .eq(RWaveModelRole::getDelFlag, false)
                .one();
        if (duplicateModelRole != null) {
            throw new InvalidParamException("型号绑定角色关联已存在");
        }

        RWaveModelRole modelRole = new RWaveModelRole();
        BeanUtils.copyProperties(updateDTO, modelRole);
        boolean result = rWaveModelRoleService.updateById(modelRole);
        return CommonResponse.success(result);
    }

    /**
     * 删除型号绑定角色（逻辑删除）
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除型号绑定角色")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        RWaveModelRole modelRole = rWaveModelRoleService.getById(id);
        if (modelRole == null || Boolean.TRUE.equals(modelRole.getDelFlag())) {
            throw new InvalidParamException("型号绑定角色不存在");
        }

        // 检查是否有绑定用户
        long userCount = rWaveModelRoleUserService.lambdaQuery()
                .eq(RWaveModelRoleUser::getModelRoleId, id)
                .eq(RWaveModelRoleUser::getDelFlag, false)
                .count();
        if (userCount > 0) {
            throw new InvalidParamException("该型号角色已绑定用户，无法删除");
        }

        modelRole.setDelFlag(true);
        boolean result = rWaveModelRoleService.updateById(modelRole);
        return CommonResponse.success(result);
    }

    /**
     * 批量删除型号绑定角色（逻辑删除）
     */
    @PostMapping("/batchDelete")
    @SatPermission(apiDesc = "批量删除型号绑定角色")
    public CommonResponse<Boolean> batchDelete(@RequestBody List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new InvalidParamException("请选择要删除的记录");
        }

        List<RWaveModelRole> modelRoles = rWaveModelRoleService.listByIds(ids);
        if (modelRoles.isEmpty()) {
            throw new InvalidParamException("型号绑定角色不存在");
        }

        // 检查是否所有记录都存在且未删除
        for (RWaveModelRole modelRole : modelRoles) {
            if (Boolean.TRUE.equals(modelRole.getDelFlag())) {
                throw new InvalidParamException("存在已删除的记录，无法重复删除");
            }
        }

        // 检查是否有绑定用户
        long userCount = rWaveModelRoleUserService.lambdaQuery()
                .in(RWaveModelRoleUser::getModelRoleId, ids)
                .eq(RWaveModelRoleUser::getDelFlag, false)
                .count();
        if (userCount > 0) {
            throw new InvalidParamException("存在型号角色已绑定用户，无法删除");
        }

        modelRoles.forEach(modelRole -> modelRole.setDelFlag(true));
        boolean result = rWaveModelRoleService.updateBatchById(modelRoles);
        return CommonResponse.success(result);
    }

    /**
     * 分页查询型号绑定角色字典（型号名称-角色名称）
     * 第一层：型号名称-角色名称（label），值为 RWaveModelRole 的 ID
     * 第二层：用户名称（label），值为用户ID
     */
    @PostMapping("/dict")
    @SatPermission(apiDesc = "分页查询型号绑定角色字典")
    public CommonResponse<IPage<WaveModelRoleDictVO>> getDict(@RequestBody @Valid WaveModelRoleDictQueryDTO queryDTO) {
        // 构建查询条件
        LambdaQueryWrapper<RWaveModelRole> queryWrapper = new LambdaQueryWrapper<>();
        
        // 根据型号ID过滤
        queryWrapper.eq(queryDTO.getModelId() != null, RWaveModelRole::getModelId, queryDTO.getModelId());
        
        // 根据needAllData决定是否过滤已删除数据
        if (!Boolean.TRUE.equals(queryDTO.getNeedAllData())) {
            queryWrapper.eq(RWaveModelRole::getDelFlag, false);
        }
        
        queryWrapper.orderByDesc(RWaveModelRole::getCreateAt);

        // 分页查询
        IPage<RWaveModelRole> page = rWaveModelRoleService.page(queryDTO, queryWrapper);
        
        // 提取所有角色ID
        Set<Long> roleIds = page.getRecords().stream()
                .map(RWaveModelRole::getRoleId)
                .collect(Collectors.toSet());

        // 批量查询角色信息
        Map<Long, String> roleIdToName = roleIds.isEmpty()
                ? Map.of()
                : bWaveRoleService.lambdaQuery()
                .in(BWaveRole::getId, roleIds)
                .eq(!Boolean.TRUE.equals(queryDTO.getNeedAllData()), BWaveRole::getDelFlag, false)
                .list()
                .stream()
                .collect(Collectors.toMap(BWaveRole::getId, BWaveRole::getRoleName));

        // 查询所有用户信息（使用 userBasicMap）
        CommonResponse<Map<Long, UserBasicInfoVo>> userResponse = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userMap = userResponse != null && userResponse.getInfo() != null 
                ? userResponse.getInfo() 
                : Map.of();

        // 转换为字典VO并添加用户子节点
        List<WaveModelRoleDictVO> dictList = new ArrayList<>();
        for (RWaveModelRole modelRole : page.getRecords()) {
            String roleName = roleIdToName.getOrDefault(modelRole.getRoleId(), "未知角色");
            
            WaveModelRoleDictVO dictVO = new WaveModelRoleDictVO();
            dictVO.setLabel(roleName);
            dictVO.setValue(modelRole.getRoleId());

            // 查询该型号-角色下的所有用户（通过 modelRoleId 关联）
            LambdaQueryWrapper<RWaveModelRoleUser> userRoleWrapper = new LambdaQueryWrapper<>();
            userRoleWrapper.eq(RWaveModelRoleUser::getModelRoleId, modelRole.getId())
                    .eq(RWaveModelRoleUser::getDelFlag, false);
            
            List<RWaveModelRoleUser> userRoles = rWaveModelRoleUserMapper.selectList(userRoleWrapper);
            
            // 构建用户子节点列表
            List<WaveModelRoleUserDictVO> userChildren = userRoles.stream()
                    .map(userRole -> {
                        UserBasicInfoVo user = userMap.get(userRole.getUserId());
                        if (user != null) {
                            return new WaveModelRoleUserDictVO(user.getNickname(), userRole.getUserId());
                        }
                        return null;
                    })
                    .filter(userDict -> userDict != null)
                    .distinct()
                    .collect(Collectors.toList());
            
            dictVO.setChildren(userChildren);
            dictList.add(dictVO);
        }

        // 构建分页返回结果
        IPage<WaveModelRoleDictVO> dictPage = page.convert(record -> null);
        dictPage.setRecords(dictList);

        return CommonResponse.success(dictPage);
    }
}

