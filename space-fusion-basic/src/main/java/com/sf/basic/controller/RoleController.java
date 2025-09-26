package com.sf.basic.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.sf.basic.model.entity.DRole;
import com.sf.basic.model.entity.DRoleGroup;
import com.sf.basic.model.vo.role.RoleGroupVO;
import com.sf.basic.model.vo.role.RoleVO;
import com.sf.basic.service.IDRoleService;
import com.sf.basic.service.IDRoleGroupService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.annotation.SatPermission;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 角色管理控制器
 */
@Slf4j
@RestController
@RequestMapping("/role")
@SatPermission(apiDesc = "角色管理控制器")
public class RoleController {

    @Autowired
    private IDRoleService roleService;

    @Autowired
    private IDRoleGroupService roleGroupService;

    /**
     * 获取角色组和角色的树形结构列表。
     * <p>
     * 返回所有角色组的层级结构列表，每个角色组包含其下的角色列表。
     * 该方法会构建角色组和角色的两层树状结构。
     *
     * @return CommonResponse<List<RoleGroupVO>> 成功时返回包含角色组和角色层级结构的通用响应对象。
     */
    @SatPermission(apiDesc = "获取角色组和角色树形列表", satellite = false)
    @PostMapping("/tree")
    public CommonResponse<List<RoleGroupVO>> tree() {
        try {
            // 获取所有角色组
            List<DRoleGroup> roleGroupList = roleGroupService.lambdaQuery()
                    .eq(DRoleGroup::getStatus, 1)
                    .orderByAsc(DRoleGroup::getCreateTime)
                    .list();

            if (CollectionUtil.isEmpty(roleGroupList)) {
                log.info("未找到任何角色组");
                return CommonResponse.success(List.of());
            }

            // 获取所有角色
            List<DRole> roleList = roleService.lambdaQuery()
                    .eq(DRole::getStatus, 1)
                    .orderByAsc(DRole::getCreateTime)
                    .list();

            // 按角色组ID分组角色
            Map<Long, List<DRole>> roleGroupMap = roleList.stream()
                    .filter(role -> role.getRoleGroupId() != null)
                    .collect(Collectors.groupingBy(DRole::getRoleGroupId));

            // 构建角色组VO列表
            List<RoleGroupVO> roleGroupVOList = roleGroupList.stream()
                    .map(roleGroup -> {
                        RoleGroupVO roleGroupVO = RoleGroupVO.transVo(roleGroup);
                        
                        // 获取该角色组下的角色列表
                        List<DRole> groupRoles = roleGroupMap.get(roleGroup.getId());
                        if (CollectionUtil.isNotEmpty(groupRoles)) {
                            List<RoleVO> roleVOList = groupRoles.stream()
                                    .map(RoleVO::transVo)
                                    .collect(Collectors.toList());
                            roleGroupVO.setRoles(roleVOList);
                        }
                        
                        return roleGroupVO;
                    })
                    .collect(Collectors.toList());

            log.info("成功获取角色组和角色树形结构，共{}个角色组", roleGroupVOList.size());
            return CommonResponse.success(roleGroupVOList);

        } catch (Exception e) {
            log.error("获取角色组和角色树形结构失败", e);
            return CommonResponse.error("获取角色组和角色树形结构失败: " + e.getMessage());
        }
    }
}
