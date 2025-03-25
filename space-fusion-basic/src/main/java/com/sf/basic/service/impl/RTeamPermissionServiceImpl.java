package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.dao.mapper.RTeamPermissionMapper;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.basic.model.dto.team.QueryAssignPermissionDTO;
import com.sf.basic.model.entity.RTeamPermission;
import com.sf.basic.model.enums.PermissionAssignTypeEnum;
import com.sf.core.model.enums.PermissionTypeEnum;
import com.sf.basic.service.IBTeamService;
import com.sf.basic.service.IRTeamMemberService;
import com.sf.basic.service.IRTeamPermissionService;
import com.sf.basic.service.ISResourceService;
import com.sf.basic.utils.MenuUtil;
import com.sf.core.model.vo.VueBigSelectVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-10-12
 */
@Slf4j
@Service
public class RTeamPermissionServiceImpl extends ServiceImpl<RTeamPermissionMapper, RTeamPermission> implements IRTeamPermissionService {

    @Autowired
    private IBTeamService teamService;

    @Autowired
    private ISResourceService resourceService;

    @Autowired
    private IRTeamMemberService teamMemberService;

    @Override
    public void queryParentTeamPermission(PermissionHandleDto permissionHandleDto, QueryAssignPermissionDTO assignPermissionDTO) {
        Long parentTeamId = assignPermissionDTO.getTeamId();
        switch (assignPermissionDTO.getAssignType()) {
            case TEAM_QUERY -> {
                parentTeamId = assignPermissionDTO.getTeamId();
                log.info("====TEAM_QUERY>>>> {}", assignPermissionDTO.getTeamId(), parentTeamId);
            }
            case CHILD_TEAM, TEAM_MEMBER_LEADER -> {
                parentTeamId = teamService.getById(assignPermissionDTO.getTeamId()).getParentId();
                log.info("{} ====TEAM_MEMBER_LEADER>>>> {}", assignPermissionDTO.getTeamId(), parentTeamId);
            }
            case TEAM_MEMBER -> {
                parentTeamId = teamMemberService.getById(assignPermissionDTO.getUserId()).getTeamId();
                log.info("{} ====TEAM_MEMBER>>>> {}", assignPermissionDTO.getTeamId(), parentTeamId);
            }
        }
        if (MenuUtil.DEF_PARENT_ID.equals(parentTeamId)) {
            handleTeam(permissionHandleDto, assignPermissionDTO);
        } else {
            queryTeamPermission(permissionHandleDto, assignPermissionDTO, parentTeamId, assignPermissionDTO.getUserId());
        }
    }

    @Override
    public void queryTeamPermission(PermissionHandleDto permissionHandleDto, QueryAssignPermissionDTO assignPermissionDTO, Long teamId, Long userId) {
        List<PermissionTypeEnum> queryType = assignPermissionDTO.getPermissionType().getQueryType();
        handlePermission(permissionHandleDto,
                lambdaQuery().select(RTeamPermission::getType, RTeamPermission::getId, RTeamPermission::getReferenceId, RTeamPermission::getSatelliteId)
                        .eq(RTeamPermission::getSubjectId, PermissionAssignTypeEnum.TEAM_MEMBER.equals(assignPermissionDTO.getAssignType()) ? userId : teamId)
                        .in(!PermissionTypeEnum.RESOURCE.equals(assignPermissionDTO.getPermissionType()), RTeamPermission::getSatelliteId, assignPermissionDTO.getSatelliteId())
                        .in(RTeamPermission::getType, queryType)
                        .list());
    }

    private void handlePermission(PermissionHandleDto permissionHandleDto, List<RTeamPermission> teamPermissionList) {
        if (CollectionUtil.isEmpty(teamPermissionList)) {
            return;
        }
        Map<Long, List<RTeamPermission>> teamPermissionMap = teamPermissionList.stream().filter(item -> PermissionTypeEnum.RESOURCE.equals(item.getType())).collect(Collectors.groupingBy(RTeamPermission::getReferenceId));
        resourceService.transAssignPermission(permissionHandleDto, teamPermissionMap);

        teamPermissionList.stream().filter(item -> !PermissionTypeEnum.RESOURCE.equals(item.getType())).forEach(teamPermission -> {
            appendPermission(permissionHandleDto, teamPermission);
        });
    }

    private void appendPermission(PermissionHandleDto permissionHandleDto, RTeamPermission teamPermission) {
        VueBigSelectVO vueBigSelectVO = null;
        switch (teamPermission.getType()) {
            case PARAM -> {
                vueBigSelectVO = appendParamPermission(permissionHandleDto, teamPermission.getReferenceId());
            }
            case PACKAGE -> {
                vueBigSelectVO = appendPackagePermission(permissionHandleDto, teamPermission.getReferenceId());
            }
            case ALL_PARAM -> {
                vueBigSelectVO = appendSatelliteParamPermission(permissionHandleDto, teamPermission.getReferenceId());
            }
            case INSTRUCTION -> {
                vueBigSelectVO = appendInstructionPermission(permissionHandleDto, teamPermission.getReferenceId());
            }
            case INSTRUCTION_GROUP -> {
                vueBigSelectVO = appendInstructionGroupPermission(permissionHandleDto, teamPermission.getReferenceId());
            }
            case ALL_INSTRUCTION -> {
                vueBigSelectVO = appendSatelliteInstructionPermission(permissionHandleDto, teamPermission.getReferenceId());
            }
        }
        if (ObjectUtil.isNotNull(vueBigSelectVO)) {
            vueBigSelectVO.putKey(teamPermission.getId());
        }
    }

    @Override
    public VueBigSelectVO appendPackagePermission(PermissionHandleDto permissionHandleDto, Long dataId) {
        // BPackage bPackage = ServiceUtil.instance.getPackageMap().get(dataId);
        // VueBigSelectVO pkgVo = VueBigSelectVO.makeRoot(bPackage);
        // ServiceUtil.instance.getPackageParamMap().get(bPackage.getId()).forEach(bParam -> {
        //     VueBigSelectVO paramVo = VueBigSelectVO.makeVo(bParam);
        //     pkgVo.getC().add(paramVo);
        // });
        // permissionHandleDto.addVo(pkgVo);
        // return pkgVo;
        return null;
    }

    @Override
    public VueBigSelectVO appendParamPermission(PermissionHandleDto permissionHandleDto, Long dataId) {
        // BParam bParam = ServiceUtil.instance.getParamMap().get(dataId);
        // BPackage bPackage = ServiceUtil.instance.getPackageMap().get(bParam.getPkgId());
        // VueBigSelectVO pkgVo = permissionHandleDto.getVo(bPackage);
        // VueBigSelectVO paramVo = VueBigSelectVO.makeVo(bParam);
        // pkgVo.getC().add(paramVo);
        // permissionHandleDto.addVo(paramVo);
        // return paramVo;
        return null;
    }

    @Override
    public VueBigSelectVO getParamVo(Long dataId) {
        // return VueBigSelectVO.makeAuthVo(ServiceUtil.instance.getParamMap().get(dataId));
        return null;
    }

    @Override
    public VueBigSelectVO appendSatelliteParamPermission(PermissionHandleDto permissionHandleDto, Long dataId) {
        // ServiceUtil.instance.getSatellitePackageMap().get(dataId).forEach(bPackage -> {
        //     appendPackagePermission(permissionHandleDto, bPackage.getId());
        // });
        return null;
    }

    @Override
    public VueBigSelectVO appendInstructionPermission(PermissionHandleDto permissionHandleDto, Long dataId) {
        // BInstruction instruction = ServiceUtil.instance.getInstructionMap().get(dataId);
        // BInstructionGroup instructionGroup = ServiceUtil.instance.getInstructionGroupMap().get(instruction.getGroupId());
        // VueBigSelectVO pkgVo = permissionHandleDto.getVo(instructionGroup);
        // VueBigSelectVO paramVo = VueBigSelectVO.makeVo(instruction);
        // pkgVo.getC().add(paramVo);
        // permissionHandleDto.addVo(pkgVo);
        // return paramVo;
        return null;
    }

    @Override
    public VueBigSelectVO appendInstructionGroupPermission(PermissionHandleDto permissionHandleDto, Long dataId) {
        // // BInstructionGroup instructionGroup = ServiceUtil.instance.getInstructionGroupMap().get(dataId);
        // // VueBigSelectVO pkgVo = VueBigSelectVO.makeRoot(instructionGroup);
        // // ServiceUtil.instance.getGroupInstructionMap().get(instructionGroup.getId()).forEach(data -> {
        // //     VueBigSelectVO paramVo = VueBigSelectVO.makeVo(data);
        // //     pkgVo.getC().add(paramVo);
        // // });
        // permissionHandleDto.addVo(pkgVo);
        // return pkgVo;
        return null;
    }

    @Override
    public VueBigSelectVO appendSatelliteInstructionPermission(PermissionHandleDto permissionHandleDto, Long dataId) {
        // ServiceUtil.instance.getSatelliteInstructionGroupMap().getOrDefault(dataId, new ArrayList<>()).forEach(instructionGroup -> {
        //     appendInstructionGroupPermission(permissionHandleDto, instructionGroup.getId());
        // });
        return null;
    }

    @Override
    public void handleTeam(PermissionHandleDto permissionHandleDto, QueryAssignPermissionDTO assignPermissionDTO) {
        switch (assignPermissionDTO.getPermissionType()) {
            case PARAM -> {
                appendSatelliteParamPermission(permissionHandleDto, assignPermissionDTO.getSatelliteId());
            }
            case INSTRUCTION -> {
                appendSatelliteInstructionPermission(permissionHandleDto, assignPermissionDTO.getSatelliteId());
            }
            case RESOURCE -> {
                if (ObjectUtil.isNotNull(assignPermissionDTO.getTeamId())) {
                    assignPermissionDTO.setSatelliteIds(teamService.getById(assignPermissionDTO.getTeamId()).transSatellitedList());
                }
                resourceService.transSystemPermission(permissionHandleDto, assignPermissionDTO.getSatelliteIds());
            }
        }
    }

}
