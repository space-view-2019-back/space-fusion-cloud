package com.sf.basic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.basic.model.dto.team.QueryAssignPermissionDTO;
import com.sf.basic.model.entity.RTeamPermission;
import com.sf.core.model.vo.VueBigSelectVO;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-10-12
 */
public interface IRTeamPermissionService extends IService<RTeamPermission> {

    void queryParentTeamPermission(PermissionHandleDto permissionHandleDto, QueryAssignPermissionDTO assignPermissionDTO);

    void queryTeamPermission(PermissionHandleDto permissionHandleDto, QueryAssignPermissionDTO assignPermissionDTO, Long subjectId);

    VueBigSelectVO appendPackagePermission(PermissionHandleDto permissionHandleDto, Long dataId);

    VueBigSelectVO appendParamPermission(PermissionHandleDto permissionHandleDto, Long dataId);

    VueBigSelectVO getParamVo(Long dataId);

    VueBigSelectVO appendSatelliteParamPermission(PermissionHandleDto permissionHandleDto, Long dataId);

    VueBigSelectVO appendInstructionPermission(PermissionHandleDto permissionHandleDto, Long dataId);

    VueBigSelectVO appendInstructionGroupPermission(PermissionHandleDto permissionHandleDto, Long dataId);

    VueBigSelectVO appendSatelliteInstructionPermission(PermissionHandleDto permissionHandleDto, Long dataId);

    void handleTeam(PermissionHandleDto permissionHandleDto, QueryAssignPermissionDTO assignPermissionDTO);

    void refreshTeamMemberPermission(List<Long> teamMemberIds);

    void refreshTeamPermission(Long teamId);

    void refreshTeamPermission(Long teamId,List<Long> removeRefIds);
}
