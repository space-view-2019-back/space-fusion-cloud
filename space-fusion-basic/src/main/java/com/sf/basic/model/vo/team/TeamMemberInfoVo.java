package com.sf.basic.model.vo.team;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.sf.basic.model.entity.BTeam;
import com.sf.basic.model.entity.RTeamMember;
import com.sf.basic.model.enums.PermissionSubjectTypeEnum;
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
     * 主题类型
     */
    private PermissionSubjectTypeEnum subjectType;

    /**
     * 用户信息
     */
    private UserBasicInfoVo userInfo;

    /**
     * 用户列表（项目组）
     */
    private List<UserBasicInfoVo> teamMemberList;

    @JsonIgnore
    /**
     * 层级（缓存）
     */
    private Integer level = 1;

    /**
     * 可删除标志
     */
    private boolean removeFlag = false;

    /**
     * 可编辑标志
     */
    private boolean editFlag = false;

    /**
     * 可分配权限标志
     */
    private boolean assignFlag = false;

    /**
     * 可查看标志
     */
    private boolean queryFlag = false;

    public TeamMemberInfoVo(Long teamId, String name, List<UserBasicInfoVo> teamMemberList) {
        this.teamId = teamId;
        this.name = name;
        this.teamMemberList = teamMemberList;
        this.subjectType = PermissionSubjectTypeEnum.TEAM;
        Collections.sort(teamMemberList, Comparator.comparing(UserBasicInfoVo::getNickname));
    }


    public TeamMemberInfoVo(UserBasicInfoVo userInfo) {
        this.userInfo = userInfo;
        this.name = userInfo.getNickname();
        this.subjectType = PermissionSubjectTypeEnum.TEAM_MEMBER;
    }

    public static TeamMemberInfoVo makeTeamVo(BTeam team, List<UserBasicInfoVo> teamMemberList) {
        TeamMemberInfoVo teamMemberInfoVo = new TeamMemberInfoVo(team.getId(), team.getName(), teamMemberList);
        teamMemberInfoVo.setLevel(teamMemberInfoVo.getLevel());
        teamMemberInfoVo.setGroupId(team.getGroupId());
        return teamMemberInfoVo;

    }

    public static TeamMemberInfoVo makeMemberVo(UserBasicInfoVo userInfo, RTeamMember teamMember) {
        boolean isLeader = teamMember.isLeader();
        TeamMemberInfoVo teamMemberVo = new TeamMemberInfoVo(userInfo);
        teamMemberVo.setRemoveFlag(!isLeader);
        teamMemberVo.setTeamMemberId(teamMember.getId());
        teamMemberVo.setEditFlag(!isLeader);
        teamMemberVo.setLevel(teamMember.getLevel());
        teamMemberVo.setTags(teamMember.getTags());
        userInfo.setLeader(isLeader);
        teamMemberVo.setGroupId(teamMember.getGroupId());
        return teamMemberVo;
    }

}
