package com.sf.basic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.dto.menu.ResourceMenuDTO;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.basic.model.entity.RTeamPermission;
import com.sf.basic.model.entity.SResource;
import com.sf.core.model.bo.sys.QuerySystemDTO;


import java.util.List;
import java.util.Map;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-09-13
 */
public interface ISResourceService extends IService<SResource> {

    void replacePermissionCode(Long parenId, String oldCode, String newCode);

    List<SResource> getDirList(QuerySystemDTO systemDTO);

    List<SResource> getMenuList(Long dirId);

    List<SResource> getResList(Long menuId);

    void validResource(SResource resource);

    void updateMoveSort(Long parentId, Integer startSort, Integer endSort, Boolean moveDown);

    void transSystemPermission(PermissionHandleDto permissionHandleDto, Map<Long, String> satelliteMap);

    void transAssignPermission(PermissionHandleDto permissionHandleDto, Map<Long, List<RTeamPermission>> teamPermissionMap);

    CommonResponse<?> saveOrUpdateMenu(ResourceMenuDTO menuDTO);
}
