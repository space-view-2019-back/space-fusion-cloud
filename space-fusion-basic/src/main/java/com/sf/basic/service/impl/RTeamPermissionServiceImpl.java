package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.controller.SystemController;
import com.sf.basic.dao.mapper.RTeamPermissionMapper;
import com.sf.basic.model.dto.team.QueryAssignPermissionDTO;
import com.sf.basic.model.entity.BTeam;
import com.sf.basic.model.entity.RTeamMember;
import com.sf.basic.model.entity.RTeamPermission;
import com.sf.basic.model.enums.ResourceRelateTypeEnum;
import com.sf.basic.service.*;
import com.sf.basic.service.feign.SatBasicFeignService;
import com.sf.basic.utils.MenuUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.core.model.dto.satellie.SatBasicSatellitesDTO;
import com.sf.core.model.enums.ResourcePermissionTypeEnum;
import com.sf.core.model.enums.TeamMemberPermissionTypeEnum;
import com.sf.core.model.enums.UserRoleEnum;
import com.sf.core.model.vo.VueBigSelectVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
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


    @Autowired(required = false)
    private SatBasicFeignService satBasicFeignService;

    @Autowired
    private IBSystemService systemService;


    @Override
    public void queryParentTeamPermission(PermissionHandleDto permissionHandleDto, QueryAssignPermissionDTO assignPermissionDTO) {
        Long parentTeamId = assignPermissionDTO.getPermissionId();
        switch (assignPermissionDTO.getPermissionType()) {
            case TEAM -> {
                BTeam team = teamService.getById(assignPermissionDTO.getPermissionId());
                if(ObjectUtil.isNull(team)) {
                    throw  new InvalidParamException(assignPermissionDTO.getPermissionType().getDesc()+",异常传值： "+ parentTeamId);
                }
                parentTeamId = team.getParentId();
                log.info("{} ====TEAM_QUERY>>>> {}", assignPermissionDTO.getPermissionId(), parentTeamId);
            }
            case CUSTOM_DEPT,CUSTOM_USER -> {
                RTeamMember teamMember = teamMemberService.getById(assignPermissionDTO.getPermissionId());
                if(ObjectUtil.isNull(teamMember)) {
                    throw  new InvalidParamException(assignPermissionDTO.getPermissionType().getDesc()+",异常传值： "+ parentTeamId);
                }
                parentTeamId = teamMember.getGroupId();
                log.info("{} ====TEAM_MEMBER>>>> {}", assignPermissionDTO.getPermissionId(), parentTeamId);
            }
        }
        BTeam parentTeam = teamService.getById(parentTeamId);
        if (MenuUtil.DEF_PARENT_ID.equals(parentTeam.getParentId())) {
            handleTeam(permissionHandleDto, assignPermissionDTO);
        } else {
            queryTeamPermission(permissionHandleDto, assignPermissionDTO, parentTeamId);
        }
    }

    @Override
    public void queryTeamPermission(PermissionHandleDto permissionHandleDto, QueryAssignPermissionDTO assignPermissionDTO, Long subjectId) {
        List<ResourcePermissionTypeEnum> queryType = assignPermissionDTO.getResourceType().getQueryType();;
        handlePermission(permissionHandleDto,
                lambdaQuery().select(RTeamPermission::getType, RTeamPermission::getId, RTeamPermission::getReferenceId, RTeamPermission::getSatelliteId)
                        .eq(RTeamPermission::getSubjectId, subjectId)
                        .in(RTeamPermission::getType, queryType)
                        .list());
    }

    private void handlePermission(PermissionHandleDto permissionHandleDto, List<RTeamPermission> teamPermissionList) {
        if (CollectionUtil.isEmpty(teamPermissionList)) {
            return;
        }
        Map<Long, List<RTeamPermission>> teamPermissionMap = teamPermissionList.stream().filter(item -> ResourcePermissionTypeEnum.RESOURCE.equals(item.getType())).collect(Collectors.groupingBy(RTeamPermission::getReferenceId));
        resourceService.transAssignPermission(permissionHandleDto, teamPermissionMap);
        teamPermissionList.stream().filter(item -> !ResourcePermissionTypeEnum.RESOURCE.equals(item.getType())).forEach(teamPermission -> {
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
//         VueBigSelectVO pkgVo = VueBigSelectVO.makeRoot(bPackage);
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
        switch (assignPermissionDTO.getResourceType()) {
            case PARAM -> {
//                appendSatelliteParamPermission(permissionHandleDto, assignPermissionDTO.getSatelliteId());
            }
            case INSTRUCTION -> {
//                appendSatelliteInstructionPermission(permissionHandleDto, assignPermissionDTO.getSatelliteId());
            }
            case RESOURCE -> {

                Map<Long, String> satelliteMap = new HashMap<>();
                if(ResourceRelateTypeEnum.SATELLITE.equals( systemService.getById(permissionHandleDto.getSystemId()).getRelatedType())
                        && ObjectUtil.isNotNull(satBasicFeignService)){
                    satelliteMap = satBasicFeignService.satelliteNameMapping().getInfo();
                }
                resourceService.transSystemPermission(permissionHandleDto, satelliteMap);
            }
        }
    }

    @Override
    public void refreshTeamMemberPermission(List<Long> teamMemberIds) {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            //刷新
            List<RTeamMember> teamMemberList = teamMemberService.lambdaQuery().in(RTeamMember::getId, teamMemberIds).list();
            teamMemberList.forEach(teamMember -> {
                teamMemberService.refreshPermission(teamMember);
            });
        });
    }

    @Override
    public void refreshTeamPermission(Long teamId) {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            //找到项目组下的所有配置信息
            List<RTeamMember> teamMemberList = teamMemberService.lambdaQuery().eq(RTeamMember::getGroupId, teamId).list();
            teamMemberList.forEach(teamMember -> {
                teamMemberService.refreshPermission(teamMember);
            });
        });
    }


    @Override
    public void refreshTeamPermission(Long teamId, List<Long> removeRefIds) {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            //1.是否有子组权限
            log.info("{} 是否有子组权限",teamId);
            List<Long> subTeamList  =  teamService.lambdaQuery().eq(BTeam::getParentId,teamId).list().stream().map(BTeam::getId).toList();
            if(CollectionUtil.isNotEmpty(subTeamList)){
                lambdaUpdate().in(RTeamPermission::getSubjectId,subTeamList).in(RTeamPermission::getReferenceId, removeRefIds).remove();
                subTeamList.forEach(curTeamId->{
                    refreshTeamPermission(curTeamId);
                    refreshTeamPermission(curTeamId,removeRefIds);
                });
            }
            log.info("{} 是否有部门权限",teamId);
            //2.是否有部门权限
            List<Long> subDeptList   =  teamMemberService.lambdaQuery().eq(RTeamMember::getGroupId,teamId)
                    .eq(RTeamMember::isUserFlag,Boolean.FALSE)
                    .eq(RTeamMember::getPermissionType, TeamMemberPermissionTypeEnum.CUSTOM_DEPT)
                    .list().stream().map(RTeamMember::getId).toList();
            if(CollectionUtil.isNotEmpty(subDeptList)){
                lambdaUpdate().in(RTeamPermission::getSubjectId,subDeptList).in(RTeamPermission::getReferenceId, removeRefIds).remove();
                refreshTeamMemberPermission(subDeptList);
            }
            log.info("{} 是否有用户自定义权限",teamId);
            //3.是否有用户自定义权限
            List<Long> customUserList   =  teamMemberService.lambdaQuery().eq(RTeamMember::getGroupId,teamId)
                    .eq(RTeamMember::isUserFlag,Boolean.TRUE)
                    .eq(RTeamMember::getUserRole, UserRoleEnum.COMMON)
                    .eq(RTeamMember::getPermissionType, TeamMemberPermissionTypeEnum.CUSTOM_USER)
                    .list().stream().map(RTeamMember::getId).toList();
            if(CollectionUtil.isNotEmpty(customUserList)){
                lambdaUpdate().in(RTeamPermission::getSubjectId,subDeptList).in(RTeamPermission::getReferenceId, removeRefIds).remove();
                refreshTeamMemberPermission(subDeptList);
            }
        });
    }

}
