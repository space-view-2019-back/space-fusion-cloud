package com.sf.quality.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.quality.model.entity.RWaveModelRole;
import com.sf.quality.model.entity.RWaveModelRoleUser;
import com.sf.quality.service.IRWaveModelRoleService;
import com.sf.quality.service.IRWaveModelRoleUserService;
import com.sf.quality.model.dto.WaveModelRoleUserCreateDTO;
import com.sf.quality.model.dto.WaveModelRoleUserListQueryDTO;
import com.sf.quality.model.dto.WaveModelRoleUserQueryDTO;
import com.sf.quality.model.dto.WaveModelRoleUserUpdateDTO;
import com.sf.quality.model.entity.BWaveModel;
import com.sf.quality.model.entity.BWaveRole;
import com.sf.quality.model.vo.RWaveModelRoleUserVO;
import com.sf.quality.service.IBWaveModelService;
import com.sf.quality.service.IBWaveRoleService;
import com.sf.quality.service.feign.SpaceFusionBasicFeignService;
import com.sf.core.model.vo.user.UserBasicInfoVo;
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
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 型号角色绑定用户管理控制器
 *
 * @author Wh
 * @since 2025-11-25
 */
@Slf4j
@RestController
@RequestMapping("/wave/model/role/user")
@RequiredArgsConstructor
@SatPermission(apiDesc = "型号角色绑定用户管理控制器")
public class WaveModelRoleUserController {

    private final IRWaveModelRoleUserService rWaveModelRoleUserService;
    private final IRWaveModelRoleService rWaveModelRoleService;
    private final IBWaveModelService bWaveModelService;
    private final IBWaveRoleService bWaveRoleService;
    private final SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    /**
     * 分页查询型号角色绑定用户列表
     */
    @PostMapping("/page")
    @SatPermission(apiDesc = "分页查询型号角色绑定用户列表")
    public CommonResponse<IPage<RWaveModelRoleUserVO>> page(@RequestBody @Valid WaveModelRoleUserQueryDTO queryDTO) {
        LambdaQueryWrapper<RWaveModelRoleUser> queryWrapper = new LambdaQueryWrapper<>();

        // 如果查询条件包含 modelId 或 roleId 或 modelName 或 roleName，需要先查询 r_wave_model_role 表
        Set<Long> modelRoleIds = null;
        
        if (queryDTO.getModelId() != null || queryDTO.getRoleId() != null 
                || StringUtils.hasText(queryDTO.getModelName()) || StringUtils.hasText(queryDTO.getRoleName())) {
            
            LambdaQueryWrapper<RWaveModelRole> modelRoleQueryWrapper = new LambdaQueryWrapper<>();
            
            // 处理 modelName 模糊查询
            if (StringUtils.hasText(queryDTO.getModelName())) {
                List<BWaveModel> matchedModels = bWaveModelService.lambdaQuery()
                        .like(BWaveModel::getModelName, queryDTO.getModelName())
                        .eq(BWaveModel::getDelFlag, false)
                        .list();
                Set<Long> modelIdsByName = matchedModels.stream().map(BWaveModel::getId).collect(Collectors.toSet());
                if (modelIdsByName.isEmpty()) {
                    IPage<RWaveModelRoleUser> empty = rWaveModelRoleUserService.page(queryDTO, new LambdaQueryWrapper<RWaveModelRoleUser>().eq(RWaveModelRoleUser::getId, -1L));
                    IPage<RWaveModelRoleUserVO> voEmpty = empty.convert(modelRoleUser -> {
                        RWaveModelRoleUserVO vo = new RWaveModelRoleUserVO();
                        BeanUtils.copyProperties(modelRoleUser, vo);
                        return vo;
                    });
                    return CommonResponse.success(voEmpty);
                }
                modelRoleQueryWrapper.in(RWaveModelRole::getModelId, modelIdsByName);
            }
            
            // 处理 roleName 模糊查询
            if (StringUtils.hasText(queryDTO.getRoleName())) {
                List<BWaveRole> matchedRoles = bWaveRoleService.lambdaQuery()
                        .like(BWaveRole::getRoleName, queryDTO.getRoleName())
                        .eq(BWaveRole::getDelFlag, false)
                        .list();
                Set<Long> roleIdsByName = matchedRoles.stream().map(BWaveRole::getId).collect(Collectors.toSet());
                if (roleIdsByName.isEmpty()) {
                    IPage<RWaveModelRoleUser> empty = rWaveModelRoleUserService.page(queryDTO, new LambdaQueryWrapper<RWaveModelRoleUser>().eq(RWaveModelRoleUser::getId, -1L));
                    IPage<RWaveModelRoleUserVO> voEmpty = empty.convert(modelRoleUser -> {
                        RWaveModelRoleUserVO vo = new RWaveModelRoleUserVO();
                        BeanUtils.copyProperties(modelRoleUser, vo);
                        return vo;
                    });
                    return CommonResponse.success(voEmpty);
                }
                modelRoleQueryWrapper.in(RWaveModelRole::getRoleId, roleIdsByName);
            }
            
            // 处理 modelId 和 roleId 精确查询
            modelRoleQueryWrapper.eq(queryDTO.getModelId() != null, RWaveModelRole::getModelId, queryDTO.getModelId())
                    .eq(queryDTO.getRoleId() != null, RWaveModelRole::getRoleId, queryDTO.getRoleId())
                    .eq(RWaveModelRole::getDelFlag, false);
            
            List<RWaveModelRole> modelRoles = rWaveModelRoleService.list(modelRoleQueryWrapper);
            modelRoleIds = modelRoles.stream().map(RWaveModelRole::getId).collect(Collectors.toSet());
            
            if (modelRoleIds.isEmpty()) {
                IPage<RWaveModelRoleUser> empty = rWaveModelRoleUserService.page(queryDTO, new LambdaQueryWrapper<RWaveModelRoleUser>().eq(RWaveModelRoleUser::getId, -1L));
                IPage<RWaveModelRoleUserVO> voEmpty = empty.convert(modelRoleUser -> {
                    RWaveModelRoleUserVO vo = new RWaveModelRoleUserVO();
                    BeanUtils.copyProperties(modelRoleUser, vo);
                    return vo;
                });
                return CommonResponse.success(voEmpty);
            }
            
            queryWrapper.in(RWaveModelRoleUser::getModelRoleId, modelRoleIds);
        }

        queryWrapper.eq(queryDTO.getModelRoleId() != null, RWaveModelRoleUser::getModelRoleId, queryDTO.getModelRoleId())
                .eq(queryDTO.getUserId() != null, RWaveModelRoleUser::getUserId, queryDTO.getUserId())
                .eq(RWaveModelRoleUser::getDelFlag, false)
                .orderByDesc(RWaveModelRoleUser::getCreateAt);

        IPage<RWaveModelRoleUser> modelRoleUserPage = rWaveModelRoleUserService.page(queryDTO, queryWrapper);

        // 预取扩展字段：型号名称、角色名称
        Set<Long> allModelRoleIds = modelRoleUserPage.getRecords().stream()
                .map(RWaveModelRoleUser::getModelRoleId)
                .collect(Collectors.toSet());
        
        Map<Long, RWaveModelRole> modelRoleMap = allModelRoleIds.isEmpty()
                ? Map.of()
                : rWaveModelRoleService.lambdaQuery()
                .in(RWaveModelRole::getId, allModelRoleIds)
                .eq(RWaveModelRole::getDelFlag, false)
                .list()
                .stream()
                .collect(Collectors.toMap(RWaveModelRole::getId, mr -> mr));

        Set<Long> modelIds = modelRoleMap.values().stream().map(RWaveModelRole::getModelId).collect(Collectors.toSet());
        Set<Long> roleIds = modelRoleMap.values().stream().map(RWaveModelRole::getRoleId).collect(Collectors.toSet());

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
        IPage<RWaveModelRoleUserVO> voPage = modelRoleUserPage.convert(modelRoleUser -> {
            RWaveModelRoleUserVO vo = new RWaveModelRoleUserVO();
            BeanUtils.copyProperties(modelRoleUser, vo);
            
            RWaveModelRole modelRole = modelRoleMap.get(modelRoleUser.getModelRoleId());
            if (modelRole != null) {
                vo.setModelId(modelRole.getModelId());
                vo.setRoleId(modelRole.getRoleId());
                vo.setModelName(modelIdToName.get(modelRole.getModelId()));
                vo.setRoleName(roleIdToName.get(modelRole.getRoleId()));
            }
            
            return vo;
        });

        return CommonResponse.success(voPage);
    }

    /**
     * 根据用户ID查询型号角色绑定用户列表
     */
    @PostMapping("/listByUserId")
    @SatPermission(apiDesc = "根据用户ID查询型号角色绑定用户列表")
    public CommonResponse<List<RWaveModelRoleUserVO>> listByUserId(@RequestParam Long userId) {
        List<RWaveModelRoleUser> modelRoleUsers = rWaveModelRoleUserService.lambdaQuery()
                .eq(RWaveModelRoleUser::getUserId, userId)
                .eq(RWaveModelRoleUser::getDelFlag, false)
                .orderByDesc(RWaveModelRoleUser::getCreateAt)
                .list();
        
        List<RWaveModelRoleUserVO> voList = modelRoleUsers.stream().map(modelRoleUser -> {
            RWaveModelRoleUserVO vo = new RWaveModelRoleUserVO();
            BeanUtils.copyProperties(modelRoleUser, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据型号角色ID查询型号角色绑定用户列表
     */
    @PostMapping("/listByModelRoleId")
    @SatPermission(apiDesc = "根据型号角色ID查询型号角色绑定用户列表")
    public CommonResponse<List<RWaveModelRoleUserVO>> listByModelRoleId(@RequestParam Long modelRoleId) {
        List<RWaveModelRoleUser> modelRoleUsers = rWaveModelRoleUserService.lambdaQuery()
                .eq(RWaveModelRoleUser::getModelRoleId, modelRoleId)
                .eq(RWaveModelRoleUser::getDelFlag, false)
                .orderByDesc(RWaveModelRoleUser::getCreateAt)
                .list();
        
        List<RWaveModelRoleUserVO> voList = modelRoleUsers.stream().map(modelRoleUser -> {
            RWaveModelRoleUserVO vo = new RWaveModelRoleUserVO();
            BeanUtils.copyProperties(modelRoleUser, vo);
            return vo;
        }).toList();

        return CommonResponse.success(voList);
    }

    /**
     * 根据ID查询型号角色绑定用户详情
     */
    @PostMapping("/getById")
    @SatPermission(apiDesc = "根据ID查询型号角色绑定用户详情")
    public CommonResponse<RWaveModelRoleUserVO> getById(@RequestParam Long id) {
        RWaveModelRoleUser modelRoleUser = rWaveModelRoleUserService.getById(id);
        if (modelRoleUser == null || Boolean.TRUE.equals(modelRoleUser.getDelFlag())) {
            throw new InvalidParamException("型号角色绑定用户不存在");
        }

        RWaveModelRoleUserVO vo = new RWaveModelRoleUserVO();
        BeanUtils.copyProperties(modelRoleUser, vo);

        return CommonResponse.success(vo);
    }

    /**
     * 新增型号角色绑定用户
     */
    @PostMapping("/save")
    @SatPermission(apiDesc = "新增型号角色绑定用户")
    public CommonResponse<Boolean> save(@Valid @RequestBody WaveModelRoleUserCreateDTO createDTO) {
        // 检查型号角色是否存在
        RWaveModelRole modelRole = rWaveModelRoleService.lambdaQuery()
                .eq(RWaveModelRole::getId, createDTO.getModelRoleId())
                .eq(RWaveModelRole::getDelFlag, false)
                .one();
        if (modelRole == null) {
            throw new InvalidParamException("型号角色绑定不存在");
        }

        // 校验用户ID是否存在
        CommonResponse<Map<Long, UserBasicInfoVo>> response = spaceFusionBasicFeignService.userBasicMap();
        if (!response.isStatus()) {
            throw new InvalidParamException("查询用户信息失败");
        }
        if (response.getInfo() == null || !response.getInfo().containsKey(createDTO.getUserId())) {
            throw new InvalidParamException("用户ID不存在或用户已离职");
        }

        // 检查关联是否已存在
        RWaveModelRoleUser existingModelRoleUser = rWaveModelRoleUserService.lambdaQuery()
                .eq(RWaveModelRoleUser::getModelRoleId, createDTO.getModelRoleId())
                .eq(RWaveModelRoleUser::getUserId, createDTO.getUserId())
                .eq(RWaveModelRoleUser::getDelFlag, false)
                .one();
        if (existingModelRoleUser != null) {
            throw new InvalidParamException("型号角色绑定用户关联已存在");
        }

        RWaveModelRoleUser modelRoleUser = new RWaveModelRoleUser();
        BeanUtils.copyProperties(createDTO, modelRoleUser);
        modelRoleUser.setDelFlag(false);
        boolean result = rWaveModelRoleUserService.save(modelRoleUser);
        return CommonResponse.success(result);
    }

    /**
     * 更新型号角色绑定用户
     */
    @PostMapping("/update")
    @SatPermission(apiDesc = "更新型号角色绑定用户")
    public CommonResponse<Boolean> update(@Valid @RequestBody WaveModelRoleUserUpdateDTO updateDTO) {
        // 检查型号角色绑定用户是否存在
        RWaveModelRoleUser existingModelRoleUser = rWaveModelRoleUserService.getById(updateDTO.getId());
        if (existingModelRoleUser == null || Boolean.TRUE.equals(existingModelRoleUser.getDelFlag())) {
            throw new InvalidParamException("型号角色绑定用户不存在");
        }

        // 检查型号角色是否存在
        RWaveModelRole modelRole = rWaveModelRoleService.lambdaQuery()
                .eq(RWaveModelRole::getId, updateDTO.getModelRoleId())
                .eq(RWaveModelRole::getDelFlag, false)
                .one();
        if (modelRole == null) {
            throw new InvalidParamException("型号角色绑定不存在");
        }

        // 校验用户ID是否存在
        CommonResponse<Map<Long, UserBasicInfoVo>> response = spaceFusionBasicFeignService.userBasicMap();
        if (!response.isStatus()) {
            throw new InvalidParamException("查询用户信息失败");
        }
        if (response.getInfo() == null || !response.getInfo().containsKey(updateDTO.getUserId())) {
            throw new InvalidParamException("用户ID不存在或用户已离职");
        }

        // 检查关联是否与其他记录重复
        RWaveModelRoleUser duplicateModelRoleUser = rWaveModelRoleUserService.lambdaQuery()
                .eq(RWaveModelRoleUser::getModelRoleId, updateDTO.getModelRoleId())
                .eq(RWaveModelRoleUser::getUserId, updateDTO.getUserId())
                .ne(RWaveModelRoleUser::getId, updateDTO.getId())
                .eq(RWaveModelRoleUser::getDelFlag, false)
                .one();
        if (duplicateModelRoleUser != null) {
            throw new InvalidParamException("型号角色绑定用户关联已存在");
        }

        RWaveModelRoleUser modelRoleUser = new RWaveModelRoleUser();
        BeanUtils.copyProperties(updateDTO, modelRoleUser);
        boolean result = rWaveModelRoleUserService.updateById(modelRoleUser);
        return CommonResponse.success(result);
    }

    /**
     * 删除型号角色绑定用户（逻辑删除）
     */
    @PostMapping("/delete")
    @SatPermission(apiDesc = "删除型号角色绑定用户")
    public CommonResponse<Boolean> delete(@RequestParam Long id) {
        RWaveModelRoleUser modelRoleUser = rWaveModelRoleUserService.getById(id);
        if (modelRoleUser == null || Boolean.TRUE.equals(modelRoleUser.getDelFlag())) {
            throw new InvalidParamException("型号角色绑定用户不存在");
        }

        modelRoleUser.setDelFlag(true);
        boolean result = rWaveModelRoleUserService.updateById(modelRoleUser);
        return CommonResponse.success(result);
    }

    /**
     * 批量删除型号角色绑定用户（逻辑删除）
     */
    @PostMapping("/batchDelete")
    @SatPermission(apiDesc = "批量删除型号角色绑定用户")
    public CommonResponse<Boolean> batchDelete(@RequestBody List<Long> ids) {
        List<RWaveModelRoleUser> modelRoleUsers = rWaveModelRoleUserService.listByIds(ids);
        if (modelRoleUsers.isEmpty()) {
            throw new InvalidParamException("型号角色绑定用户不存在");
        }

        modelRoleUsers.forEach(modelRoleUser -> modelRoleUser.setDelFlag(true));
        boolean result = rWaveModelRoleUserService.updateBatchById(modelRoleUsers);
        return CommonResponse.success(result);
    }

    /**
     * 根据型号角色ID查询绑定的用户ID列表（分页）
     * 根据needAllData参数决定是否过滤离职用户
     */
    @PostMapping("/getUserIdList")
    @SatPermission(apiDesc = "根据型号角色ID查询绑定的用户ID列表")
    public CommonResponse<List<Long>> getUserIdList(@RequestBody @Valid WaveModelRoleUserListQueryDTO queryDTO) {
        // 检查型号角色是否存在
        RWaveModelRole modelRole = rWaveModelRoleService.lambdaQuery()
                .eq(RWaveModelRole::getId, queryDTO.getModelRoleId())
                .eq(RWaveModelRole::getDelFlag, false)
                .one();
        if (modelRole == null) {
            throw new InvalidParamException("型号角色绑定不存在");
        }

        // 构建查询条件
        LambdaQueryWrapper<RWaveModelRoleUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(RWaveModelRoleUser::getModelRoleId, queryDTO.getModelRoleId());
        
        // 根据needAllData决定是否过滤已删除数据
        if (!Boolean.TRUE.equals(queryDTO.getNeedAllData())) {
            queryWrapper.eq(RWaveModelRoleUser::getDelFlag, false);
        }
        
        queryWrapper.orderByDesc(RWaveModelRoleUser::getCreateAt);

        // 分页查询
        IPage<RWaveModelRoleUser> page = rWaveModelRoleUserService.page(queryDTO, queryWrapper);
        
        // 提取所有用户ID
        List<Long> userIds = page.getRecords().stream()
                .map(RWaveModelRoleUser::getUserId)
                .distinct()
                .collect(Collectors.toList());

        // 根据needAllData决定是否过滤离职用户
        if (Boolean.TRUE.equals(queryDTO.getNeedAllData())) {
            // 需要所有数据，包括离职用户，调用 getBasicInfoAll
            CommonResponse<Map<Long, UserBasicInfoVo>> response = spaceFusionBasicFeignService.getBasicInfoAll();
            if (!response.isStatus()) {
                throw new InvalidParamException("查询用户信息失败");
            }
            if (response.getInfo() != null) {
                Map<Long, UserBasicInfoVo> allUserMap = response.getInfo();
                // 过滤出存在于用户基础信息中的用户ID
                userIds = userIds.stream()
                        .filter(allUserMap::containsKey)
                        .collect(Collectors.toList());
            }
        } else {
            // 只需要在线用户，调用 userBasicMap 过滤离职用户
            CommonResponse<Map<Long, UserBasicInfoVo>> response = spaceFusionBasicFeignService.userBasicMap();
            if (!response.isStatus()) {
                throw new InvalidParamException("查询所有用户信息失败");
            }
            if (response.getInfo() != null) {
                Map<Long, UserBasicInfoVo> onlineUserMap = response.getInfo();
                // 过滤出在线用户
                userIds = userIds.stream()
                        .filter(onlineUserMap::containsKey)
                        .collect(Collectors.toList());
            }
        }

        return CommonResponse.success(userIds);
    }
}

