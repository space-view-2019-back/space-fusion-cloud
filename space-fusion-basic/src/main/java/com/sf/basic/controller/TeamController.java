package com.sf.basic.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.sf.basic.service.*;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.model.bo.permission.PermissionHandleDto;
import com.sf.basic.model.dto.permission.AuthPermissionDTO;
import com.sf.basic.model.dto.team.*;
import com.sf.basic.model.vo.team.TeamMemberInfoVo;

import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;

import com.sf.basic.model.entity.BTeam;
import com.sf.basic.model.entity.RTeamMember;
import com.sf.basic.model.entity.RTeamPermission;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.utils.ServiceUtil;
import com.sf.core.model.enums.TeamMemberPermissionTypeEnum;
import com.sf.core.model.enums.UserRoleEnum;
import com.sf.core.model.vo.VueBigSelectVO;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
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

    @Autowired
    private IBDeptService deptService;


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
        BTeam team = teamService.getById(teamId);
        if (ObjectUtil.isNull(team)) {
            return CommonResponse.errorID();
        }
        if (team.getLevel().equals(SfCoreSystemGlobalConstant.TOP_LEVEL)) {
            return CommonResponse.error("禁止删除");
        }
        //避免直接删除
        long teamTotal = teamService.lambdaQuery().eq(BTeam::getParentId, teamId).count();
        if (teamTotal > 0) {
            return CommonResponse.error("存在子团队，请先移除");
        }
        long teamMemberTotal = teamMemberService.lambdaQuery().eq(RTeamMember::getTeamId, teamId).count();
        if (teamMemberTotal > 0) {
            return CommonResponse.error("存在用户，请先移除");
        }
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
     * 保存项目组。
     * <p>
     * 处理项目组的新增或更新操作，并返回成功响应。
     *
     * @param teamDTO 项目组的数据传输对象，包含项目组的详细信息。
     * @return CommonResponse<?> 返回操作结果，成功时返回通用响应对象。
     */
    @SatPermission(apiDesc = "保存项目组", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@Valid @RequestBody ManageTeamDTO teamDTO) {
        BTeam parentTeam = teamService.getById(teamDTO.getParentId());
        if (ObjectUtil.isNull(parentTeam)) {
            return CommonResponse.error("parentId");
        }
        BTeam team = teamDTO.tranEty(parentTeam);
        if (ObjectUtil.isNotNull(team.getId())) {
            BTeam dbTeam = teamService.getById(team.getId());
            if (ObjectUtil.isNull(dbTeam)) {
                return CommonResponse.errorID();
            }
            teamService.updateById(team);
        } else {
            team.setSystemId(parentTeam.getSystemId());
            team.setId(IdUtil.getSnowflakeNextId());
            team.setGroupId(team.getId());
            teamService.save(team);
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
        EntityValidateUtil.valid(teamMemberDTO.getAssignRangeInfo());
        BTeam team = teamService.getById(teamMemberDTO.getTeamId());
        if (ObjectUtil.isNull(team)) {
            return CommonResponse.errorID();
        }
        Set<Long> teamRefSets =  teamMemberService.lambdaQuery().eq(RTeamMember::getGroupId, team.getGroupId()).list().stream().map(RTeamMember::getRefId)
                .collect(Collectors.toSet());

        List<Long> dataIds  = new ArrayList<>(teamMemberDTO.getAssignRangeInfo().getDataIds());
        List<Long> mubDataIds  = dataIds.stream().filter( teamRefSets::contains).toList();
        if (CollectionUtil.isNotEmpty(mubDataIds)) {
            return CommonResponse.error("当前选项已重复："+JacksonUtil.toJsonString(mubDataIds));
        }

//        validResourceList(teamMemberDTO.getResourceList());
        Long loginId = SpaceFusionStpUtil.getLoginId();
        AssignRangeInfoDTO assignRangeInfoDTO = teamMemberDTO.getAssignRangeInfo();
        if (assignRangeInfoDTO.isUser()) {
            Map<Long, UserBasicInfoVo> userBasicInfoVos = userService.basicInfoMapAll(new ArrayList<>());
            assignRangeInfoDTO.getDataIds().removeIf(userBasicInfoVos::containsKey);
        } else {
            Map<Long, String> deptMap = deptService.deptMap();
            assignRangeInfoDTO.getDataIds().removeIf(deptMap::containsKey);
        }
        if (CollectionUtil.isNotEmpty(assignRangeInfoDTO.getDataIds())) {
            throw new InvalidParamException("异常ID：" + JacksonUtil.toJsonString(assignRangeInfoDTO.getDataIds()));
        }
        teamMemberDTO.getAssignRangeInfo().setDataIds(dataIds);
        teamMemberService.saveBatch(teamMemberDTO.tranEty(loginId,team));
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
        RTeamMember teamMember = teamMemberService.getById(teamMemberId);
        if (ObjectUtil.isNull(teamMember)) {
            return CommonResponse.errorID();
        }
        // 组员和组员的权限删除

        long permissionCount = teamPermissionService.lambdaQuery().in(RTeamPermission::getSubjectId, teamMemberId).count();
        teamPermissionService.lambdaUpdate().in(RTeamPermission::getSubjectId, teamMemberId).remove();
        if (permissionCount > 0) {
            teamMemberService.refreshPermission(teamMember);
        }
        teamMemberService.removeById(teamMemberId);
        return CommonResponse.success();
    }

    /**
     * 分配权限,作用于项目组，自定义权限用户和部门
     * @param assignTeamPermissionDTO
     * @return
     */
    @SatPermission(apiDesc = "分配权限", satellite = false)
    @PostMapping("/assignPermission")
    public CommonResponse<?> assignPermission(@Valid @RequestBody AssignPermissionDTO assignTeamPermissionDTO) {
        validResourceList(assignTeamPermissionDTO.getResourceList());
        if(TeamMemberPermissionTypeEnum.TEAM.equals(assignTeamPermissionDTO.getPermissionType()) ){
            return assignTeamPermission(assignTeamPermissionDTO);
        }
        return assignTamMemberPermission(assignTeamPermissionDTO);
    }


    private CommonResponse<?> assignTamMemberPermission(@Valid @RequestBody AssignPermissionDTO teamMemberDTO) {
        List<RTeamMember> teamMemberList = teamMemberService.lambdaQuery().in(RTeamMember::getId, teamMemberDTO.getPermissionIds()).list();
        if (teamMemberList.size() != teamMemberDTO.getPermissionIds().size()) {
            return CommonResponse.error("permissionIds");
        }
        Set<Integer> levelSet = teamMemberList.stream().map(RTeamMember::getLevel).collect(Collectors.toSet());
        if (levelSet.size() != 1) {
            return CommonResponse.error("permissionIds，不在同一级别");
        }
        // 验证资源列表的合法性
        validResourceList(teamMemberDTO.getResourceList());
        Long loginId = SpaceFusionStpUtil.getLoginId();

        // 获取权限变更信息
        PermissionChangeDTO permissionChangeDTO = teamMemberDTO.permissionChange();
        if (CollectionUtil.isNotEmpty(permissionChangeDTO.getRemoveList())) {
            List<RTeamPermission> teamPermissionList = teamPermissionService.lambdaQuery().in(RTeamPermission::getId, permissionChangeDTO.getRemoveList()).list();
            if (teamPermissionList.size() != permissionChangeDTO.getRemoveList().size()) {
                return CommonResponse.error("删除节点异常");
            }
            // 指定权限
            teamPermissionService.removeBatchByIds(permissionChangeDTO.getRemoveList());
        }

        if (CollectionUtil.isNotEmpty(permissionChangeDTO.getAddList())) {
            List<RTeamPermission> saveList = new ArrayList<>();
            Long systemId = teamMemberList.getFirst().getSystemId();
            teamMemberList.forEach(teamMember -> {
                saveList.addAll(permissionChangeDTO.getAddList().stream().map(item -> item.makeTeamMember(teamMember, loginId,systemId)).collect(Collectors.toList()));
            });
            // 为指定成员添加权限
            teamPermissionService.saveBatch(saveList);
        }
        teamPermissionService.refreshTeamMemberPermission(teamMemberDTO.getPermissionIds());
        return CommonResponse.success();
    }

    private CommonResponse<?> assignTeamPermission(AssignPermissionDTO assignTeamPermissionDTO) {
        Long loginId = SpaceFusionStpUtil.getLoginId();
        BTeam team = teamService.getById(assignTeamPermissionDTO.getPermissionIds().getFirst());
        if (ObjectUtil.isNull(team)) {
            return CommonResponse.errorID();
        }
        PermissionChangeDTO permissionChangeDTO = assignTeamPermissionDTO.permissionChange();
        if (CollectionUtil.isNotEmpty(permissionChangeDTO.getRemoveList())) {
            List<RTeamPermission> teamPermissionList = teamPermissionService.lambdaQuery().in(RTeamPermission::getId, permissionChangeDTO.getRemoveList()).list();
            if (teamPermissionList.size() != permissionChangeDTO.getRemoveList().size()) {
                return CommonResponse.error("删除节点异常");
            }
            //找到下级所有的相关资源ID，都需要移除掉
            //            List<Long> removeRefIds = teamPermissionList.stream().map(RTeamPermission::getReferenceId).toList();
            //            List<Long> removeReSubjectIds = teamMemberService.lambdaQuery().eq(RTeamMember::getTeamId, team.getId()).gt(RTeamMember::getLevel, team.getLevel())
            //                    .select(RTeamMember::getId).list().stream().map(RTeamMember::getTeamId).toList();
            //            teamPermissionService.lambdaUpdate()
            //                    .eq(RTeamPermission::getSubjectId, removeReSubjectIds)
            //                    .in(RTeamPermission::getReferenceId, removeRefIds).remove();
            // 移除
            teamPermissionService.removeBatchByIds(permissionChangeDTO.getRemoveList());
        }

        if (CollectionUtil.isNotEmpty(permissionChangeDTO.getAddList())) {
            // 新增
            teamPermissionService.saveBatch(permissionChangeDTO.getAddList().stream().map(item -> item.makeTeam(team.getId(), loginId,team.getSystemId())).collect(Collectors.toList()));
        }

//        VirtualThreadExecutorSingleton.getInstance().execute(() -> teamPermissionService.refreshTeamPermission(team.getId()));
        return CommonResponse.success();
    }

    private void validResourceList(List<AuthPermissionDTO> resourceList) {
        // if (CollectionUtil.isNotEmpty(resourceList)
        //         && ObjectUtil.isNull(resourceList.getFirst().getSatelliteId())) {
        //     throw new InvalidParamException("资源授权时必传:卫星ID");
        // }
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
    public CommonResponse<List<VueBigSelectVO>> queryPermission(@RequestBody @Valid QueryAssignPermissionDTO assignPermissionDTO) {
        PermissionHandleDto permissionHandleDto = new PermissionHandleDto(assignPermissionDTO.getSystemId()),
                selectHandleDto = new PermissionHandleDto(assignPermissionDTO.getSystemId());
        // 上级team的权限
        teamPermissionService.queryParentTeamPermission(permissionHandleDto, assignPermissionDTO);
        // 这种是修改，需要回显选中的参数
        teamPermissionService.queryTeamPermission(selectHandleDto, assignPermissionDTO, assignPermissionDTO.getPermissionId());
        if (CollectionUtil.isNotEmpty(selectHandleDto.getVueBigSelectVOList())) {
            permissionHandleDto.setSelectActive(selectHandleDto);
        }
        return CommonResponse.success(permissionHandleDto.getVueBigSelectVOList());
    }

    /**
     * 设置管理员信息，会在普通用户和管理之间互相切换
     * @param teamMemberId
     * @return
     */
    @SatPermission(apiDesc = "设置管理员", satellite = false)
    @PostMapping("/setAdmin")
    public CommonResponse<List<VueSelectVO>> setAdmin(@RequestParam Long teamMemberId) {
        RTeamMember teamMember = teamMemberService.getById(teamMemberId);
        if (ObjectUtil.isNull(teamMember)
            ||  teamMember.getPermissionType().equals(TeamMemberPermissionTypeEnum.CUSTOM_DEPT)) {
            return CommonResponse.errorID();
        }
        UserRoleEnum userRole  = UserRoleEnum.COMMON;
       if( teamMember.getUserRole().commonRole()){
           userRole = SfCoreSystemGlobalConstant.TOP_LEVEL.equals(teamMember.getLevel())?UserRoleEnum.ADMIN:UserRoleEnum.SUB_ADMIN;
       }

        if(teamMember.getPermissionType().equals(TeamMemberPermissionTypeEnum.CUSTOM_USER)){
            //自定义转组
            teamPermissionService.lambdaUpdate().eq(RTeamPermission::getSubjectId,teamMemberId).remove();
        }
        teamMemberService.lambdaUpdate()
                .set(RTeamMember::getUserRole, userRole)
                .set(RTeamMember::getPermissionType, TeamMemberPermissionTypeEnum.TEAM)
                .eq(RTeamMember::getId, teamMember.getId())
                .update();
        return CommonResponse.success();
    }

    /**
     * 设置用户权限类型，会在组权限和定义权限互相切换
     * @param teamMemberId
     * @return
     */
    @SatPermission(apiDesc = "设置用户权限类型", satellite = false)
    @PostMapping("/setCustomPermission")
    public CommonResponse<List<VueSelectVO>> setCustomPermission(@RequestParam Long teamMemberId) {
        RTeamMember teamMember = teamMemberService.getById(teamMemberId);
        if (ObjectUtil.isNull(teamMember)
                || teamMember.getPermissionType().equals(TeamMemberPermissionTypeEnum.CUSTOM_DEPT)) {
            return CommonResponse.errorID();
        }
        TeamMemberPermissionTypeEnum permissionType  = TeamMemberPermissionTypeEnum.CUSTOM_USER;
        if(!teamMember.getPermissionType().equals(TeamMemberPermissionTypeEnum.TEAM)){
            //自定义转组
            permissionType = TeamMemberPermissionTypeEnum.TEAM;
            teamPermissionService.lambdaUpdate().eq(RTeamPermission::getSubjectId,teamMemberId).remove();
        }
        teamMemberService.lambdaUpdate()
                .set(RTeamMember::getPermissionType, permissionType)
                .set(RTeamMember::getUserRole, UserRoleEnum.COMMON)
                .eq(RTeamMember::getId, teamMember.getId())
                .update();
        return CommonResponse.success();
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
                    .select(RTeamMember::getRefId).eq(RTeamMember::getGroupId, groupId).list().stream().map(item -> item.getRefId().toString()).collect(Collectors.toSet());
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

}