package com.sf.basic.model.vo.team;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.basic.model.entity.BTeam;
import com.sf.basic.model.entity.RTeamMember;
import com.sf.core.model.enums.TeamMemberPermissionTypeEnum;
import com.sf.core.model.enums.UserRoleEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TeamMemberInfoVo {

    /**
     * 项目组成员的唯一标识ID
     */
    private Long teamMemberId;

    /**
     * 组ID
     */
    private Long teamId;

    /**
     * 分组ID
     */
    private Long groupId;


    /**
     * 项目组成员标签
     */
    private String tags;

    /**
     * 项目的名称，必须唯一且不可为空
     */
    private String name;

    /**
     * 用户信息
     */
    private UserBasicInfoVo userInfo;

    /**
     * 用户角色
     */
    private UserRoleEnum userRole;

    /**
     * 用户列表（项目组）
     */
    private List<UserBasicInfoVo> teamMemberList;

    /**
     * 权限类型
     */
    private TeamMemberPermissionTypeEnum permissionType;

    /**
     * 主题类型
     */
    private TeamMemberPermissionTypeEnum subjectType;

    @JsonIgnore
    /**
     * 层级（缓存）
     */
    private Integer level = 1;

    public TeamMemberInfoVo(Long teamId, String name, List<UserBasicInfoVo> teamMemberList) {
        this.teamId = teamId;
        this.name = name;
        this.teamMemberList = teamMemberList;
        this.subjectType = TeamMemberPermissionTypeEnum.TEAM;
        Collections.sort(teamMemberList, Comparator.comparing(UserBasicInfoVo::getNickname));
    }

    public TeamMemberInfoVo(UserBasicInfoVo userInfo) {
        this.userInfo = userInfo;
        this.name = userInfo.getNickname();
        this.subjectType = TeamMemberPermissionTypeEnum.CUSTOM_USER;
    }

    public TeamMemberInfoVo(String deptName) {
        this.name = deptName;
        this.subjectType = TeamMemberPermissionTypeEnum.CUSTOM_DEPT;
    }

    public static TeamMemberInfoVo makeTeamVo(BTeam team, List<UserBasicInfoVo> teamMemberList) {
        TeamMemberInfoVo teamMemberInfoVo = new TeamMemberInfoVo(team.getId(), team.getName(), teamMemberList);
        teamMemberInfoVo.setLevel(teamMemberInfoVo.getLevel());
        teamMemberInfoVo.setGroupId(team.getGroupId());
        teamMemberInfoVo.setPermissionType(TeamMemberPermissionTypeEnum.TEAM);
        return teamMemberInfoVo;
    }

    public static TeamMemberInfoVo makeMemberVo( UserBasicInfoVo userInfo, RTeamMember teamMember) {
        TeamMemberInfoVo teamMemberVo = new TeamMemberInfoVo(userInfo);
        teamMemberVo.setTeamMemberId(teamMember.getId());
        teamMemberVo.setLevel(teamMember.getLevel());
        teamMemberVo.setTags(teamMember.getTags());
        teamMemberVo.setGroupId(teamMember.getGroupId());
        teamMemberVo.setUserRole(teamMember.getUserRole());
        teamMemberVo.setPermissionType(teamMember.getPermissionType());
        return teamMemberVo;
    }

    public static TeamMemberInfoVo makeDeptVo( String deptName, RTeamMember teamMember) {
        TeamMemberInfoVo teamMemberVo = new TeamMemberInfoVo(deptName);
        teamMemberVo.setTeamMemberId(teamMember.getId());
        teamMemberVo.setLevel(teamMember.getLevel());
        teamMemberVo.setTags(teamMember.getTags());
        teamMemberVo.setGroupId(teamMember.getGroupId());
        teamMemberVo.setPermissionType(TeamMemberPermissionTypeEnum.CUSTOM_DEPT);
        return teamMemberVo;
    }


}
