package com.sf.basic.controller;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.basic.model.dto.permission.AuthPermissionDTO;
import com.sf.basic.model.dto.team.*;
import com.sf.basic.model.enums.PermissionAssignTypeEnum;
import com.sf.core.model.bo.sys.QuerySystemDTO;
import com.sf.basic.model.vo.team.TeamMemberInfoVo;
import com.sf.basic.utils.MenuUtil;

import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;

import com.sf.basic.model.entity.BTeam;
import com.sf.basic.model.entity.RTeamMember;
import com.sf.basic.model.entity.RTeamPermission;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.vo.team.ShowTeamVo;
import com.sf.basic.service.IBTeamService;
import com.sf.basic.service.IRTeamMemberService;
import com.sf.basic.service.IRTeamPermissionService;
import com.sf.basic.service.ISUserService;
import com.sf.basic.utils.ServiceUtil;
import com.sf.core.model.enums.UserRoleEnum;
import com.sf.core.model.vo.VueBigSelectVO;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 项目组管理
 */
@RestController
@RequestMapping("/team")
@SatPermission(apiDesc = "项目组接口", satellite = false)
public class TeamController {

    @Autowired
    private IBTeamService teamService;

    @Autowired
    private IRTeamMemberService teamMemberService;

    @Autowired
    private IRTeamPermissionService teamPermissionService;

    @Autowired
    private ISUserService userService;


    /**
     * 获取项目组列表。
     * <p>
     * 获取所有项目组的列表，并返回成功响应。
     *
     * @return CommonResponse<List < ShowTeamVo>> 返回包含项目组列表的通用响应对象。
     */
    @SatPermission(apiDesc = "项目组列表", satellite = false)
    @PostMapping("/list")
    public CommonResponse<List<ShowTeamVo>> list(@RequestBody @Valid QuerySystemDTO systemDTO) {
        return CommonResponse.success(teamService.teamlist(systemDTO));
    }


    /**
     * 根据卫星获取项目组人员清单。
     * <p>
     * 根据提供的卫星ID获取项目组人员清单，并返回成功响应。
     *
     * @return CommonResponse<List < ShowTeamVo>> 返回包含项目组列表的通用响应对象。
     */
    @SatPermission(apiDesc = "项目组人员清单")
    @PostMapping("/memberList")
    public CommonResponse<List<VueSelectVO>> memberList(@RequestBody @Valid QueryMemberListDTO queryDTO) {
        return CommonResponse.success(teamService.memberList(queryDTO));
    }

    /**
     * 删除项目组。
     * <p>
     * 根据提供的项目组ID删除对应的项目组，并返回成功响应。
     *
     * @param teamId Long 项目组的唯一标识ID。
     * @return CommonResponse<?> 返回通用成功响应对象。
     */
    @SatPermission(apiDesc = "删除项目组", satellite = false)
    @PostMapping("/remove")
    public CommonResponse<?> remove(@RequestParam Long teamId) {
        teamService.removeTeam(teamId);
        return CommonResponse.success();
    }


    /**
     * 更新项目组成员标签。
     * <p>
     * 根据提供的成员ID和标签信息，更新项目组成员的标签，并返回成功响应。
     *
     * @param memberTagDTO UpdateMemberTagDTO 包含成员ID和新标签的对象，数据通过请求体传入，并需进行校验。
     * @return CommonResponse<?> 返回通用成功响应对象。
     */
    @SatPermission(apiDesc = "项目组成员标签变更", satellite = false)
    @PostMapping("/updateMemberTag")
    public CommonResponse<?> updateMemberTag(@Valid @RequestBody UpdateMemberTagDTO memberTagDTO) {
        teamMemberService.lambdaUpdate()
                .eq(RTeamMember::getId, memberTagDTO.getId())
                .set(RTeamMember::getTags, memberTagDTO.getTags())
                .update();
        return CommonResponse.success();
    }


    /**
     * 移除项目组成员。
     * <p>
     * 根据提供的成员ID，删除指定的项目组成员，并返回成功响应。
     *
     * @param teamMemberId Long 项目组成员的唯一标识ID，通过请求参数传入。
     * @return CommonResponse<?> 返回通用成功响应对象。
     */
    @SatPermission(apiDesc = "移除项目组成员", satellite = false)
    @PostMapping("/removeMember")
    public CommonResponse<?> removeMember(@RequestParam Long teamMemberId) {
        // 组员和组员的权限删除
        teamPermissionService.lambdaUpdate().in(RTeamPermission::getSubjectId, teamMemberId).remove();
        teamMemberService.lambdaUpdate().eq(RTeamMember::getId, teamMemberId).eq(RTeamMember::isLeader, Boolean.FALSE).remove();
        return CommonResponse.success();
    }

    /**
     * 项目组调整操作。
     * <p>
     * 处理项目组的新增或更新操作，并返回成功响应。
     *
     * @param teamDTO 项目组的数据传输对象，包含项目组的详细信息。
     * @return CommonResponse<?> 返回操作结果，成功时返回通用响应对象。
     */
    @SatPermission(apiDesc = "项目组调整", satellite = false)
    @PostMapping("/manage")
    public CommonResponse<?> manage(@Valid @RequestBody ManageTeamDTO teamDTO) {
        if (SpaceFusionStpUtil.isCommonUser()) {
            return CommonResponse.forbidden();
        }

        validResourceList(teamDTO.getResourceList());
        Long loginId = SpaceFusionStpUtil.getLoginId();
        BTeam team = teamDTO.tranEty();
        team.setParentId(MenuUtil.DEF_PARENT_ID);

        PermissionChangeDTO permissionChangeDTO = teamDTO.permissionChange();
        if (ObjectUtil.isNotNull(team.getId())) {
            BTeam dbTeam = teamService.getById(team.getId());
            if (ObjectUtil.isNull(dbTeam)) {
                return CommonResponse.validateErrorMsg("id");
            }
            teamMemberService.addTeamLeaderMember(CollUtil.subtract(teamDTO.getLeaderList(), dbTeam.transLeaderIdList()), loginId, team.getId());
            teamMemberService.removeTeamMember(CollUtil.subtract(dbTeam.transLeaderIdList(), teamDTO.getLeaderList()), team.getId());

            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                // 看是否有卫星移除，有移除，需要移除相关的权限
                Collection<Long> diffSatelliteList = CollUtil.subtract(dbTeam.transSatellitedList(), teamDTO.getSatelliteList());
                if (CollectionUtil.isNotEmpty(diffSatelliteList)) {
                    // 移除权限
                    teamPermissionService.lambdaUpdate().eq(RTeamPermission::getGroupId, team.getId()).in(RTeamPermission::getSatelliteId, diffSatelliteList).remove();
                }
                if (CollectionUtil.isNotEmpty(permissionChangeDTO.getRemoveList())) {
                    // 移除
                    teamPermissionService.removeBatchByIds(permissionChangeDTO.getRemoveList());
                }
                if (CollectionUtil.isNotEmpty(permissionChangeDTO.getAddList())) {
                    // 新增
                    teamPermissionService.saveBatch(permissionChangeDTO.getAddList().stream().map(item -> item.makeTeam(team.getId(), loginId)).collect(Collectors.toList()));
                }
            });
            teamService.updateById(team);
        } else {
            team.setId(IdUtil.getSnowflakeNextId());
            team.setGroupId(team.getId());
            teamService.save(team);
            // 增加默认分组
            teamMemberService.addTeamLeaderMember(teamDTO.getLeaderList(), loginId, team.getId());
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                if (CollectionUtil.isNotEmpty(permissionChangeDTO.getAddList())) {
                    // 新增
                    teamPermissionService.saveBatch(permissionChangeDTO.getAddList().stream().map(item -> item.makeTeam(team.getId(), loginId)).collect(Collectors.toList()));
                }
            });
        }
        return CommonResponse.success();
    }

    /**
     * 项目子组调整。
     * <p>
     * 根据请求数据调整项目子组信息，包括创建、更新子组及管理其权限变更。
     * 如果传入的子组存在，则执行更新操作，并在后台异步处理权限的添加和移除。
     * 如果子组不存在，则创建新的子组。
     *
     * @param teamDTO ManageChildTeamDTO 项目子组的传输对象，包含子组和权限变更的信息。
     * @return CommonResponse<?> 返回通用响应对象，表示操作结果。
     */
    @SatPermission(apiDesc = "项目子组调整", satellite = false)
    @PostMapping("/manageChild")
    public CommonResponse<?> manageChild(@Valid @RequestBody ManageChildTeamDTO teamDTO) {
        validResourceList(teamDTO.getResourceList());
        Long loginId = SpaceFusionStpUtil.getLoginId();
        BTeam team = teamDTO.tranEty();
        if (ObjectUtil.isNull(team.getParentId())) {
            return CommonResponse.validateErrorMsg("parentId");
        }
        BTeam parentTeam = teamService.getById(team.getParentId());
        if (ObjectUtil.isNull(parentTeam)) {
            return CommonResponse.validateErrorMsg("parentId");
        }
        team.setLevel(parentTeam.getLevel() + 1);
        team.setGroupId(parentTeam.getGroupId());
        PermissionChangeDTO permissionChangeDTO = teamDTO.permissionChange();
        if (ObjectUtil.isNotNull(team.getId())) {
            BTeam dbTeam = teamService.getById(team.getId());
            if (ObjectUtil.isNull(dbTeam)) {
                return CommonResponse.validateErrorMsg("id");
            }
            teamMemberService.addTeamLeaderMember(CollUtil.subtract(teamDTO.getLeaderList(), dbTeam.transLeaderIdList()), loginId, team.getId());
            teamMemberService.removeTeamMember(CollUtil.subtract(dbTeam.transLeaderIdList(), teamDTO.getLeaderList()), team.getId());

            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                if (CollectionUtil.isNotEmpty(permissionChangeDTO.getRemoveList())) {
                    // 移除
                    teamPermissionService.removeBatchByIds(permissionChangeDTO.getRemoveList());
                }
                if (CollectionUtil.isNotEmpty(permissionChangeDTO.getAddList())) {
                    // 新增
                    teamPermissionService.saveBatch(permissionChangeDTO.getAddList().stream().map(item -> item.makeTeam(team.getId(), loginId)).collect(Collectors.toList()));
                }
            });
            teamService.updateById(team);

        } else {
            teamService.save(team);
            teamMemberService.addTeamLeaderMember(teamDTO.getLeaderList(), loginId, team.getId());
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                if (CollectionUtil.isNotEmpty(permissionChangeDTO.getAddList())) {
                    // 新增
                    teamPermissionService.saveBatch(permissionChangeDTO.getAddList().stream().map(item -> item.makeTeam(team.getId(), loginId)).collect(Collectors.toList()));
                }
            });
        }
        return CommonResponse.success();
    }

    /**
     * 添加项目组成员。
     * <p>
     * 根据请求数据将新成员添加到指定的项目组，并异步处理权限的添加。
     * 如果提供了权限变更信息，将为新成员批量添加相应的权限。
     *
     * @param teamMemberDTO AddTeamMemberDTO 添加成员的传输对象，包含成员列表及权限变更信息。
     * @return CommonResponse<?> 返回通用响应对象，表示操作结果。
     */
    @SatPermission(apiDesc = "添加项目组成员", satellite = false)
    @PostMapping("/addMember")
    public CommonResponse<?> addMember(@Valid @RequestBody AddTeamMemberDTO teamMemberDTO) {
        validResourceList(teamMemberDTO.getResourceList());

        Long loginId = SpaceFusionStpUtil.getLoginId();

        List<RTeamMember> teamMemberList = teamMemberDTO.tranEty(loginId);

        teamMemberService.saveBatch(teamMemberList);

        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            PermissionChangeDTO permissionChangeDTO = teamMemberDTO.permissionChange();
            if (CollectionUtil.isNotEmpty(permissionChangeDTO.getAddList())) {
                // 为指定成员添加权限
                teamMemberList.forEach(teamMember -> {
                    teamPermissionService.saveBatch(permissionChangeDTO.getAddList().stream().map(item -> item.makeTeamMember(teamMember.getUserId(), teamMember.getId(), loginId)).collect(Collectors.toList()));
                });
            }
        });
        return CommonResponse.success();
    }

    /**
     * 项目组成员权限分配。
     * <p>
     * 根据请求数据为指定成员分配或移除权限。
     * 如果提供了权限变更信息，将批量处理权限的添加和移除。
     *
     * @param teamMemberDTO AssignTamMemberPermissionDTO 权限分配的传输对象，包含成员 ID、项目组 ID 和权限变更信息。
     * @return CommonResponse<?> 返回通用响应对象，表示操作结果。
     */
    @SatPermission(apiDesc = "项目组成员权限分配", satellite = false)
    @PostMapping("/memberPermissionAssign")
    public CommonResponse<?> memberPermissionAssign(@Valid @RequestBody AssignTamMemberPermissionDTO teamMemberDTO) {
        // 验证资源列表的合法性
        validResourceList(teamMemberDTO.getResourceList());

        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 获取权限变更信息
        PermissionChangeDTO permissionChangeDTO = teamMemberDTO.permissionChange();
        if (CollectionUtil.isNotEmpty(permissionChangeDTO.getRemoveList())) {
            // 移除指定成员的权限
            teamPermissionService.removeBatchByIds(permissionChangeDTO.getRemoveList());
        }
        if (CollectionUtil.isNotEmpty(permissionChangeDTO.getAddList())) {

            Long userId = teamMemberService.getById(teamMemberDTO.getUserId()).getUserId();

            // 为指定成员添加权限
            teamPermissionService.saveBatch(permissionChangeDTO.getAddList().stream().map(item -> item.makeTeamMember(userId, teamMemberDTO.getUserId(), loginId)).collect(Collectors.toList()));
        }

        return CommonResponse.success();
    }

    private void validResourceList(List<AuthPermissionDTO> resourceList) {
        // if (CollectionUtil.isNotEmpty(resourceList)
        //         && ObjectUtil.isNull(resourceList.getFirst().getSatelliteId())) {
        //     throw new InvalidParamException("资源授权时必传:卫星ID");
        // }
    }

    /**
     * 获取项目组成员列表。
     * <p>
     * 根据查询条件获取指定项目组的成员列表，并返回成功响应。
     *
     * @param teamMemberDTO QueryTeamMemberDTO 查询条件的传输对象，包含项目组 ID 及其他过滤条件。
     * @return CommonResponse<List < TeamMemberInfoVo>> 返回包含项目组成员列表的通用响应对象。
     */
    @SatPermission(apiDesc = "项目组成员列表", satellite = false)
    @PostMapping("/teamMemberList")
    public CommonResponse<List<TeamMemberInfoVo>> teamMemberList(@RequestBody @Valid QueryTeamMemberDTO teamMemberDTO) {
        return CommonResponse.success(teamMemberService.teamMemberList(teamMemberDTO));
    }


    /**
     * 获取权限分配情况。
     * <p>
     * 根据分配类型和条件查询权限的分配情况，并返回相应的响应。
     * 如果是普通用户且请求为项目组权限查询，则返回禁止访问的响应。
     * 当传入的团队 ID 不为空时，表示需要回显选中的参数（编辑模式）。
     *
     * @param assignPermissionDTO QueryAssignPermissionDTO 查询条件的传输对象，包含分配类型和团队 ID。
     * @return CommonResponse<TeamMemberVo> 返回包含权限分配情况的通用响应对象，或禁止访问的响应。team
     */
    @SatPermission(apiDesc = "获取权限分配情况", satellite = false)
    @PostMapping("/queryPermission")
    public CommonResponse<List<VueBigSelectVO>> teamMemberList(@RequestBody @Valid QueryAssignPermissionDTO assignPermissionDTO) {
        boolean isCommonUser = SpaceFusionStpUtil.isCommonUser();
        PermissionHandleDto permissionHandleDto = new PermissionHandleDto(assignPermissionDTO.getSystemId()),
                selectHandleDto = new PermissionHandleDto(assignPermissionDTO.getSystemId());
        // if (assignPermissionDTO.getPermissionType().equals(PermissionTypeEnum.RESOURCE)
        //         && CollectionUtil.isEmpty(assignPermissionDTO.getSatelliteIds())) {
        //     return CommonResponse.validateError("资源必传卫星ID列表");
        // }
        switch (assignPermissionDTO.getAssignType()) {
            case TEAM -> {
                if (isCommonUser) {
                    return CommonResponse.forbidden();
                }
                teamPermissionService.handleTeam(permissionHandleDto, assignPermissionDTO);
                if (ObjectUtil.isNotNull(assignPermissionDTO.getTeamId())) {
                    // 回显选中的参数
                    teamPermissionService.queryTeamPermission(selectHandleDto, assignPermissionDTO, assignPermissionDTO.getTeamId(), null);
                }
            }
            case TEAM_QUERY -> {
                teamPermissionService.queryParentTeamPermission(permissionHandleDto, assignPermissionDTO);
            }

            case CHILD_TEAM, TEAM_MEMBER_LEADER -> {
                if (ObjectUtil.isNotNull(assignPermissionDTO.getTeamId())) {
                    // 上级team的权限
                    teamPermissionService.queryParentTeamPermission(permissionHandleDto, assignPermissionDTO);
                    // 这种是修改，需要回显选中的参数
                    teamPermissionService.queryTeamPermission(selectHandleDto, assignPermissionDTO, assignPermissionDTO.getTeamId(), null);
                } else {
                    assignPermissionDTO.setAssignType(PermissionAssignTypeEnum.TEAM);
                    teamPermissionService.queryParentTeamPermission(permissionHandleDto, assignPermissionDTO);
                }
            }

            case TEAM_MEMBER -> {
                if (ObjectUtil.isEmpty(assignPermissionDTO.getUserId())) {
                    throw new InvalidParamException("userId必传");
                }
                assignPermissionDTO.setAssignType(PermissionAssignTypeEnum.CHILD_TEAM);
                // 上级team的权限
                teamPermissionService.queryParentTeamPermission(permissionHandleDto, assignPermissionDTO);
                if (ObjectUtil.isNotNull(assignPermissionDTO.getUserId())) {
                    // 这种是修改，需要回显选中的参数
                    assignPermissionDTO.setAssignType(PermissionAssignTypeEnum.TEAM_MEMBER);
                    teamPermissionService.queryTeamPermission(selectHandleDto, assignPermissionDTO, assignPermissionDTO.getTeamId(), assignPermissionDTO.getUserId());
                }
            }
        }
        if (CollectionUtil.isNotEmpty(selectHandleDto.getVueBigSelectVOList())) {
            permissionHandleDto.setSelectActive(selectHandleDto);
        }
        return CommonResponse.success(permissionHandleDto.getVueBigSelectVOList());
    }


    /**
     * 获取可分配用户列表。
     * <p>
     * 返回系统中可分配到项目组的用户列表，并以通用响应的形式返回。
     *
     * @param groupId 项目组的唯一标识符，用于获取对应的项目组列表。
     * @return CommonResponse<List < VueSelectVO>> 返回包含可分配用户列表的通用响应对象。
     */
    @SatPermission(apiDesc = "可分配用户列表", satellite = false)
    @GetMapping("/userList")
    public CommonResponse<List<VueSelectVO>> userList(Long groupId) {
        List<VueSelectVO> vueSelectVOS = JacksonUtil.jsonToList(JacksonUtil.toJsonString(ServiceUtil.instance.getUserGroupList()), VueSelectVO.class);
        if (ObjectUtil.isNotNull(groupId)) {
            // 清理掉已分配的用户
            Set<String> teamMemberSet = teamMemberService.lambdaQuery()
                    .select(RTeamMember::getUserId).eq(RTeamMember::getGroupId, groupId).list().stream().map(item -> item.getUserId().toString()).collect(Collectors.toSet());
            // 清理掉非普通用户
            teamMemberSet.addAll(
                    userService.lambdaQuery()
                            .select(SUser::getId).ne(SUser::getRole, UserRoleEnum.COMMON).list().stream().map(item -> item.getId().toString()).collect(Collectors.toSet()));

            removeAssignTeamMember(vueSelectVOS, teamMemberSet);
        }
        new VueSelectVO().removeEmptyNode(vueSelectVOS);
        return CommonResponse.success(vueSelectVOS);
    }

    public void removeAssignTeamMember(List<VueSelectVO> handleList, Set<String> teamMemberSet) {
        if (CollectionUtil.isNotEmpty(handleList)) {
            handleList.forEach(selectVO -> {
                if (CollectionUtil.isNotEmpty(selectVO.getChildren())) {
                    selectVO.getChildren().removeIf(item -> teamMemberSet.remove(item.getValue()));
                    removeAssignTeamMember(selectVO.getChildren(), teamMemberSet);
                }
            });
        }
    }


    /**
     * 获取项目组选择列表。
     * <p>
     * 返回系统中指定项目组的选择列表，并以通用响应的形式返回。
     *
     * @param groupId 项目组的唯一标识符，用于获取对应的项目组列表。
     * @return CommonResponse<List < VueSelectVO>> 返回包含项目组选择列表的通用响应对象。
     */
    @SatPermission(apiDesc = "项目组选择列表", satellite = false)
    @PostMapping("/teamList")
    public CommonResponse<List<VueSelectVO>> teamList(@RequestParam Long groupId) {
        return CommonResponse.success(teamMemberService.teamList(groupId));
    }

    /**
     * 校验当前用户在指定项目组的创建权限。
     * <p>
     * 该方法检查当前登录用户是否在指定项目组中担任组长。对于普通用户，将根据其在项目组中的角色返回是否具备创建权限。
     * 如果用户是其他类型的用户（如管理员），则默认返回具有创建权限。
     *
     * @param groupId 项目组的唯一标识符，用于查询当前用户在该项目组的角色信息。
     * @return CommonResponse<Boolean> 返回一个通用响应对象，包含用户是否具备项目组创建权限的布尔值。
     * - 如果用户是普通用户，将返回其是否为组长的权限。
     * - 如果用户是其他类型的用户，将返回 TRUE，表示具备创建权限。
     */
    @SatPermission(apiDesc = "校验当前用户在项目组的创建权限", satellite = false)
    @PostMapping("/validCreate")
    public CommonResponse<Boolean> validCreate(@RequestParam Long groupId) {
        if (SpaceFusionStpUtil.isCommonUser()) {
            RTeamMember teamMember = teamMemberService.lambdaQuery().eq(RTeamMember::getGroupId, groupId).eq(RTeamMember::getUserId,
                    SpaceFusionStpUtil.getLoginId()).one();
            return CommonResponse.success(teamMember.isLeader());
        }
        return CommonResponse.success(Boolean.TRUE);
    }

}