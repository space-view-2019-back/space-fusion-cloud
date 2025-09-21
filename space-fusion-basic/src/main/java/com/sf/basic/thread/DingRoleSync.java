package com.sf.basic.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
// 钉钉角色API响应类导入
// import com.dingtalk.api.response.OapiV2RoleListResponse;
// import com.dingtalk.api.response.OapiV2RoleSimplelistResponse;
// import com.dingtalk.api.response.OapiV2RoleGetrolegroupResponse;
import com.sf.basic.model.entity.DRole;
import com.sf.basic.model.entity.DRoleGroup;
import com.sf.basic.model.entity.RUserRole;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.service.IDRoleService;
import com.sf.basic.service.IDRoleGroupService;
import com.sf.basic.service.IRUserRoleService;
import com.sf.basic.service.ISUserService;
import com.sf.basic.utils.DingDingUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.taobao.api.ApiException;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 钉钉角色组同步线程
 * 用于自动同步钉钉角色组列表及其管理范围
 */
@Slf4j
public class DingRoleSync extends Thread {

    @Override
    public void run() {
        log.info("===========开始同步钉钉角色组=========");
        
        IDRoleService roleService = SpringUtil.getBean(IDRoleService.class);
        IDRoleGroupService roleGroupService = SpringUtil.getBean(IDRoleGroupService.class);
        IRUserRoleService userRoleService = SpringUtil.getBean(IRUserRoleService.class);
        ISUserService userService = SpringUtil.getBean(ISUserService.class);

        try {
            // 获取所有钉钉角色组
            List<Map<String, Object>> roleGroupList = DingDingUtil.dingUtil.getRoleGroupList();
            if (CollectionUtil.isEmpty(roleGroupList)) {
                log.info("未获取到钉钉角色组数据");
                return;
            }

            // 获取现有角色组数据
            List<DRoleGroup> existingRoleGroups = roleGroupService.lambdaQuery().list();
            Map<String, DRoleGroup> existingRoleGroupMap = existingRoleGroups.stream()
                    .collect(Collectors.toMap(DRoleGroup::getDingGroupId, Function.identity()));

            // 获取现有角色数据
            List<DRole> existingRoles = roleService.lambdaQuery().list();
            Map<String, DRole> existingRoleMap = existingRoles.stream()
                    .collect(Collectors.toMap(DRole::getDingRoleId, Function.identity()));

            // 获取现有用户角色关联数据
            List<RUserRole> existingUserRoles = userRoleService.lambdaQuery().list();
            Map<String, RUserRole> existingUserRoleMap = existingUserRoles.stream()
                    .collect(Collectors.toMap(
                            ur -> ur.getDingUserId() + "_" + ur.getDingRoleId(), 
                            Function.identity()
                    ));

            // 获取所有用户数据
            List<SUser> allUsers = userService.lambdaQuery()
                    .isNotNull(SUser::getDingId)
                    .list();
            Map<String, SUser> userDingMap = allUsers.stream()
                    .filter(user -> StrUtil.isNotBlank(user.getDingId()))
                    .collect(Collectors.toMap(SUser::getDingId, Function.identity()));

            List<DRoleGroup> addRoleGroups = new ArrayList<>();
            List<DRoleGroup> updateRoleGroups = new ArrayList<>();
            List<DRole> addRoles = new ArrayList<>();
            List<DRole> updateRoles = new ArrayList<>();
            List<RUserRole> addUserRoles = new ArrayList<>();
            List<RUserRole> updateUserRoles = new ArrayList<>();

            // 同步角色组和角色
            for (Map<String, Object> roleGroup : roleGroupList) {
                try {
                    syncRoleGroup(roleGroup, existingRoleGroupMap, addRoleGroups, updateRoleGroups,
                            existingRoleMap, addRoles, updateRoles, userDingMap, 
                            existingUserRoleMap, addUserRoles, updateUserRoles);
                } catch (Exception e) {
                    log.error("同步角色组 {} 失败", roleGroup.get("name"), e);
                }
            }

            // 批量保存和更新数据
            if (CollectionUtil.isNotEmpty(addRoleGroups)) {
                roleGroupService.saveBatch(addRoleGroups);
                log.info("新增角色组 {} 个", addRoleGroups.size());
            }

            if (CollectionUtil.isNotEmpty(updateRoleGroups)) {
                roleGroupService.updateBatchById(updateRoleGroups);
                log.info("更新角色组 {} 个", updateRoleGroups.size());
            }

            if (CollectionUtil.isNotEmpty(addRoles)) {
                roleService.saveBatch(addRoles);
                log.info("新增角色 {} 个", addRoles.size());
            }

            if (CollectionUtil.isNotEmpty(updateRoles)) {
                roleService.updateBatchById(updateRoles);
                log.info("更新角色 {} 个", updateRoles.size());
            }

            if (CollectionUtil.isNotEmpty(addUserRoles)) {
                userRoleService.saveBatch(addUserRoles);
                log.info("新增用户角色关联 {} 个", addUserRoles.size());
            }

            if (CollectionUtil.isNotEmpty(updateUserRoles)) {
                userRoleService.updateBatchById(updateUserRoles);
                log.info("更新用户角色关联 {} 个", updateUserRoles.size());
            }

            // 清理已删除的角色关联
            cleanupDeletedUserRoles(existingUserRoles, addUserRoles, updateUserRoles, userRoleService);

            log.info("===========钉钉角色组同步完成=========");

        } catch (Exception e) {
            log.error("同步钉钉角色组失败", e);
        }
    }

    /**
     * 同步角色组
     */
    private void syncRoleGroup(Map<String, Object> roleGroup,
                              Map<String, DRoleGroup> existingRoleGroupMap,
                              List<DRoleGroup> addRoleGroups,
                              List<DRoleGroup> updateRoleGroups,
                              Map<String, DRole> existingRoleMap,
                              List<DRole> addRoles,
                              List<DRole> updateRoles,
                              Map<String, SUser> userDingMap,
                              Map<String, RUserRole> existingUserRoleMap,
                              List<RUserRole> addUserRoles,
                              List<RUserRole> updateUserRoles) throws ApiException {

        String groupName = (String) roleGroup.get("name");
        String dingGroupId = String.valueOf(roleGroup.get("id"));
        
        log.info("同步角色组: {}", groupName);

        // 先同步角色组信息
        DRoleGroup existingRoleGroup = existingRoleGroupMap.get(dingGroupId);
        DRoleGroup dRoleGroup = new DRoleGroup();
        dRoleGroup.setDingGroupId(dingGroupId);
        dRoleGroup.setGroupName(groupName);
        dRoleGroup.setDescription((String) roleGroup.get("desc"));
        dRoleGroup.setStatus(1);
        dRoleGroup.setSyncTime(LocalDateTime.now());

        if (ObjectUtil.isNull(existingRoleGroup)) {
            // 新增角色组
            dRoleGroup.setId(IdUtil.getSnowflakeNextId());
            dRoleGroup.setCreateTime(LocalDateTime.now());
            dRoleGroup.setUpdateTime(LocalDateTime.now());
            addRoleGroups.add(dRoleGroup);
            existingRoleGroupMap.put(dingGroupId, dRoleGroup);
            log.info("新增角色组: {}", dRoleGroup.getGroupName());
        } else {
            // 更新角色组
            dRoleGroup.setId(existingRoleGroup.getId());
            dRoleGroup.setCreateTime(existingRoleGroup.getCreateTime());
            dRoleGroup.setUpdateTime(LocalDateTime.now());
            updateRoleGroups.add(dRoleGroup);
            log.info("更新角色组: {}", dRoleGroup.getGroupName());
        }

        // 直接从角色组数据中获取角色列表（getRoleGroupList已经返回了完整的角色信息）
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> roleList = (List<Map<String, Object>>) roleGroup.get("roles");
        
        if (CollectionUtil.isEmpty(roleList)) {
            log.info("角色组 {} 下没有角色", groupName);
            return;
        }

        log.info("角色组 {} 下有 {} 个角色", groupName, roleList.size());
        for (Map<String, Object> role : roleList) {
            try {
                // 验证角色ID的有效性
                Object roleIdObj = role.get("id");
                if (roleIdObj == null) {
                    log.warn("角色 {} 的ID为空，跳过同步", role.get("name"));
                    continue;
                }
                
                Long roleId;
                try {
                    roleId = Long.valueOf(roleIdObj.toString());
                } catch (NumberFormatException e) {
                    log.warn("角色 {} 的ID格式无效: {}，跳过同步", role.get("name"), roleIdObj);
                    continue;
                }
                
                // 检查角色ID是否看起来像有效的时间戳（可能是无效的ID）
                // 放宽条件：只检查明显的时间戳格式（13位数字且大于某个合理范围）
                if (roleId > 1000000000000L && roleId < 9999999999999L && roleId.toString().length() == 13) {
                    log.warn("角色 {} 的ID看起来像时间戳: {}，可能是无效的钉钉角色ID，跳过同步", 
                            role.get("name"), roleId);
                    continue;
                }
                
                log.info("开始同步角色: {} (ID: {})", role.get("name"), roleId);
                syncRole(role, dRoleGroup, existingRoleMap, addRoles, updateRoles, 
                        userDingMap, existingUserRoleMap, addUserRoles, updateUserRoles);
                log.info("角色 {} 同步完成", role.get("name"));
            } catch (Exception e) {
                log.error("同步角色 {} 失败", role.get("name"), e);
            }
        }
    }

    /**
     * 同步单个角色
     */
    private void syncRole(Map<String, Object> role,
                         DRoleGroup roleGroup,
                         Map<String, DRole> existingRoleMap,
                         List<DRole> addRoles,
                         List<DRole> updateRoles,
                         Map<String, SUser> userDingMap,
                         Map<String, RUserRole> existingUserRoleMap,
                         List<RUserRole> addUserRoles,
                         List<RUserRole> updateUserRoles) throws ApiException {

        String dingRoleId = String.valueOf(role.get("id"));
        DRole existingRole = existingRoleMap.get(dingRoleId);

        // 获取角色详情
        Map<String, Object> roleDetail = DingDingUtil.dingUtil.getRoleDetail((Long) role.get("id"));
        
        DRole dRole = new DRole();
        dRole.setDingRoleId(dingRoleId);
        dRole.setRoleName((String) role.get("name"));
        dRole.setDingGroupId(roleGroup.getDingGroupId()); // 关联钉钉角色组ID
        dRole.setRoleGroupId(roleGroup.getId()); // 关联系统角色组ID
        dRole.setIsNecessary((Boolean) role.get("necessary"));
        dRole.setDescription((String) role.get("desc"));
        dRole.setStatus(1);
        dRole.setSyncTime(LocalDateTime.now());

        // 处理管理范围数据
        if (ObjectUtil.isNotNull(roleDetail)) {
            dRole.setVisibleUsers(JacksonUtil.toJsonString(roleDetail.get("visibleUsers")));
            dRole.setVisibleDepts(JacksonUtil.toJsonString(roleDetail.get("visibleDepts")));
            dRole.setWarningUsers(JacksonUtil.toJsonString(roleDetail.get("warningUsers")));
            dRole.setWarningDepts(JacksonUtil.toJsonString(roleDetail.get("warningDepts")));
        }

        if (ObjectUtil.isNull(existingRole)) {
            // 新增角色
            dRole.setId(IdUtil.getSnowflakeNextId());
            dRole.setCreateTime(LocalDateTime.now());
            dRole.setUpdateTime(LocalDateTime.now());
            addRoles.add(dRole);
            existingRoleMap.put(dingRoleId, dRole);
            log.info("新增角色: {} (钉钉ID: {}, 系统ID: {})", dRole.getRoleName(), dingRoleId, dRole.getId());
        } else {
            // 更新角色
            dRole.setId(existingRole.getId());
            dRole.setCreateTime(existingRole.getCreateTime());
            dRole.setUpdateTime(LocalDateTime.now());
            updateRoles.add(dRole);
            log.info("更新角色: {} (钉钉ID: {}, 系统ID: {})", dRole.getRoleName(), dingRoleId, dRole.getId());
        }

        // 同步角色下的用户
        syncRoleUsers((Long) role.get("id"), dRole, userDingMap, existingUserRoleMap, addUserRoles, updateUserRoles);
    }

    /**
     * 同步角色下的用户
     */
    private void syncRoleUsers(Long roleId,
                              DRole dRole,
                              Map<String, SUser> userDingMap,
                              Map<String, RUserRole> existingUserRoleMap,
                              List<RUserRole> addUserRoles,
                              List<RUserRole> updateUserRoles) throws ApiException {

        log.info("开始同步角色 {} (ID: {}) 下的用户", dRole.getRoleName(), roleId);
        List<Map<String, Object>> roleUsers = DingDingUtil.dingUtil.getRoleUserList(roleId);
        
        if (CollectionUtil.isEmpty(roleUsers)) {
            log.warn("角色 {} (ID: {}) 下没有用户，可能的原因：1.角色确实没有用户 2.API调用失败 3.权限不足", 
                    dRole.getRoleName(), roleId);
            return;
        }
        
        log.info("角色 {} (ID: {}) 下有 {} 个用户", dRole.getRoleName(), roleId, roleUsers.size());

        for (Map<String, Object> user : roleUsers) {
            String dingUserId = (String) user.get("userId");
            String dingRoleId = String.valueOf(roleId);
            String userRoleKey = dingUserId + "_" + dingRoleId;

            SUser sUser = userDingMap.get(dingUserId);
            if (ObjectUtil.isNull(sUser)) {
                log.warn("用户 {} 在系统中不存在，跳过", dingUserId);
                continue;
            }

            RUserRole existingUserRole = existingUserRoleMap.get(userRoleKey);
            RUserRole userRole = new RUserRole();
            userRole.setUserId(sUser.getId());
            userRole.setRoleId(dRole.getId());
            userRole.setDingUserId(dingUserId);
            userRole.setDingRoleId(dingRoleId);
            userRole.setAssignedAt(LocalDateTime.now());
            userRole.setSyncTime(LocalDateTime.now());
            userRole.setStatus(1);

            if (ObjectUtil.isNull(existingUserRole)) {
                // 新增用户角色关联
                userRole.setId(IdUtil.getSnowflakeNextId());
                addUserRoles.add(userRole);
                existingUserRoleMap.put(userRoleKey, userRole);
                log.info("新增用户角色关联: {} (用户ID: {}) -> {} (角色ID: {})", 
                        sUser.getNickname(), sUser.getId(), dRole.getRoleName(), dRole.getId());
            } else {
                // 更新用户角色关联
                userRole.setId(existingUserRole.getId());
                userRole.setAssignedAt(existingUserRole.getAssignedAt());
                updateUserRoles.add(userRole);
                log.info("更新用户角色关联: {} (用户ID: {}) -> {} (角色ID: {})", 
                        sUser.getNickname(), sUser.getId(), dRole.getRoleName(), dRole.getId());
            }
        }
    }

    /**
     * 清理已删除的用户角色关联
     */
    private void cleanupDeletedUserRoles(List<RUserRole> existingUserRoles,
                                       List<RUserRole> addUserRoles,
                                       List<RUserRole> updateUserRoles,
                                       IRUserRoleService userRoleService) {
        
        Set<Long> keepUserRoleIds = new HashSet<>();
        addUserRoles.forEach(ur -> keepUserRoleIds.add(ur.getId()));
        updateUserRoles.forEach(ur -> keepUserRoleIds.add(ur.getId()));

        List<Long> deleteUserRoleIds = existingUserRoles.stream()
                .filter(ur -> !keepUserRoleIds.contains(ur.getId()))
                .map(RUserRole::getId)
                .collect(Collectors.toList());

        if (CollectionUtil.isNotEmpty(deleteUserRoleIds)) {
            userRoleService.removeByIds(deleteUserRoleIds);
            log.info("清理已删除的用户角色关联 {} 个", deleteUserRoleIds.size());
        }
    }
}
