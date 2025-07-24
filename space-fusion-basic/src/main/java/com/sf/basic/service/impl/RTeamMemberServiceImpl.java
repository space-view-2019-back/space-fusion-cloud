package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.dao.mapper.RTeamMemberMapper;
import com.sf.basic.model.dto.team.QueryTeamMemberDTO;
import com.sf.basic.model.entity.BTeam;
import com.sf.basic.model.entity.RTeamMember;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.enums.PermissionSubjectTypeEnum;
import com.sf.basic.model.vo.team.TeamMemberInfoVo;
import com.sf.basic.service.IBTeamService;
import com.sf.basic.service.IRTeamMemberService;
import com.sf.basic.service.ISUserService;
import com.sf.basic.utils.MenuUtil;
import com.sf.core.model.bo.user.LoginUserInfo;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-10-12
 */
@Service
public class RTeamMemberServiceImpl extends ServiceImpl<RTeamMemberMapper, RTeamMember> implements IRTeamMemberService {

    @Autowired
    private RTeamMemberMapper teamMemberMapper;

    @Autowired
    private ISUserService userService;

    @Autowired
    private IBTeamService teamService;

    @Override
    public List<TeamMemberInfoVo> teamMemberList(QueryTeamMemberDTO teamMemberDTO) {
        Map<Long, UserBasicInfoVo> basicInfoVoMap = userService.basicInfoMap(null);

        List<TeamMemberInfoVo> teamMemberVoList = lambdaQuery().eq(RTeamMember::getTeamId, teamMemberDTO.getTeamId()).list()
                .stream().filter(item-> basicInfoVoMap.containsKey(item.getUserId())).map(item -> TeamMemberInfoVo.makeMemberVo(basicInfoVoMap.get(item.getUserId()), item)
                ).collect(Collectors.toList());
        Collections.sort(teamMemberVoList, Comparator.comparing(TeamMemberInfoVo::getName));

        teamMemberVoList.addAll(
                teamService.lambdaQuery().eq(BTeam::getParentId, teamMemberDTO.getTeamId()).list().stream().map(item ->
                        TeamMemberInfoVo.makeTeamVo(item,
                                item.transLeaderIdList().stream().map(basicInfoVoMap::get).filter(ObjectUtil::isNotNull).collect(Collectors.toList())
                        )).toList());
        LoginUserInfo loginUserInfo = SpaceFusionStpUtil.getLoginInfo();
        if (loginUserInfo.isCommonUser()) {
            // 找出当前用户参与的层级
            Long loginId = loginUserInfo.getUserId();
            RTeamMember teamMember = lambdaQuery().eq(RTeamMember::getGroupId, teamMemberDTO.getGroupId()).eq(RTeamMember::getUserId, loginId).one();
            if (teamMember.isLeader()) {
                // 组员按钮显示
                teamMemberVoList.stream().filter(item -> item.getLevel() >= teamMember.getLevel()).forEach(item -> {
                    if (PermissionSubjectTypeEnum.TEAM_MEMBER.equals(item.getSubjectType())) {
                        boolean isLeader = item.getUserInfo().getLeader();
                        item.setEditFlag(!isLeader);
                        item.setRemoveFlag(!isLeader);
                    } else {
                        item.setEditFlag(Boolean.TRUE);
                        item.setRemoveFlag(Boolean.TRUE);
                    }
                    item.setQueryFlag(Boolean.TRUE);
                });
            }
        } else {
            teamMemberVoList.forEach(item -> {
                if (PermissionSubjectTypeEnum.TEAM_MEMBER.equals(item.getSubjectType())) {
                    item.setEditFlag(Boolean.TRUE);
                    item.setQueryFlag(Boolean.TRUE);
                    if (!item.getUserInfo().getLeader()) {
                        item.setQueryFlag(Boolean.FALSE);
                        item.setAssignFlag(Boolean.TRUE);
                        item.setRemoveFlag(Boolean.TRUE);
                    }
                }
                if (PermissionSubjectTypeEnum.TEAM.equals(item.getSubjectType())) {
                    item.setAssignFlag(Boolean.TRUE);
                    item.setRemoveFlag(Boolean.TRUE);
                }
            });
        }
        return teamMemberVoList;
    }

    @Override
    public List<VueSelectVO> teamList(Long groupId) {
        LoginUserInfo loginUserInfo = SpaceFusionStpUtil.getLoginInfo();
        List<BTeam> teamList = null;
        if (loginUserInfo.isCommonUser()) {
            // 找出当前用户参与的层级
            Long loginId = loginUserInfo.getUserId();
            RTeamMember teamMember = lambdaQuery().eq(RTeamMember::getGroupId, groupId).eq(RTeamMember::getUserId, loginId).one();
            if (teamMember.isLeader()) {
                teamList = teamService.lambdaQuery().eq(BTeam::getGroupId, groupId).gt(BTeam::getLevel, teamMember.getLevel()).list();
            }
        } else {
            teamList = teamService.lambdaQuery().eq(BTeam::getGroupId, groupId).list();
        }
        return teamList(teamList);
    }

    @Override
    public void addTeamMember(Collection<Long> userList, Long loginId, Long groupId) {
        if (CollectionUtil.isNotEmpty(userList)) {
            saveBatch(userList.stream().map(item -> new RTeamMember(groupId, item, loginId, groupId)).collect(Collectors.toList()));
        }
    }

    @Override
    public void addTeamLeaderMember(Collection<Long> userList, Long loginId, Long groupId) {
        saveBatch(userList.stream().map(item -> {
            RTeamMember teamMember = new RTeamMember(groupId, item, loginId, groupId);
            teamMember.setLeader(Boolean.TRUE);
            return teamMember;
        }).collect(Collectors.toList()));
    }

    @Override
    public void removeTeamMember(Collection<Long> userList, Long groupId) {
        if (CollectionUtil.isNotEmpty(userList)) {
            lambdaUpdate().eq(RTeamMember::getTeamId, groupId).in(RTeamMember::getUserId, userList).remove();
        }
    }

    @Override
    public List<SUser> findOmdTeamUser(Long satelliteId) {

        // return teamMemberMapper.getTeamUser(satelliteId, SystemGlobalConstant.OMD_TEAM);
        return new ArrayList<>();
    }


    @Override
    public List<Long> getMemberTeamIdList(Long loginId, Long satelliteId) {
        List<Long> memberTeamList = new ArrayList<>();
        memberTeamList.add(loginId);
        /* 先找到用户在当前卫星下的项目组,多星的卫星ID为0，假数据 */
        RTeamMember teamMember = teamMemberMapper.getMemberTeam(loginId, satelliteId.toString());
        if (teamMember != null) {
            /* 不是最顶层，找当前项目组的所有下级列表 */
            if (teamMember.getTeamId().equals(teamMember.getGroupId())) {
                Map<Long, List<BTeam>> teamGroupMap = teamService.lambdaQuery().select(BTeam::getId, BTeam::getParentId).eq(BTeam::getGroupId, teamMember.getGroupId()).list().stream()
                        .collect(Collectors.groupingBy(BTeam::getId));
                putTeamId(teamMember.getTeamId(), teamGroupMap, memberTeamList);
            }
        }
        return memberTeamList;
    }

    /**
     * @param parentId       上级ID
     * @param teamGroupMap   项目组MAP
     * @param memberTeamList 项目组ID集合
     */
    private void putTeamId(Long parentId, Map<Long, List<BTeam>> teamGroupMap, List<Long> memberTeamList) {
        if (ObjectUtil.isNotNull(parentId) && CollectionUtil.isNotEmpty(memberTeamList)) {
            memberTeamList.add(parentId);
            List<BTeam> teamList = teamGroupMap.get(parentId);
            if (CollectionUtil.isNotEmpty(teamList)) {
                teamGroupMap.remove(parentId);
                teamList.forEach(item -> {
                    putTeamId(item.getId(), teamGroupMap, memberTeamList);
                });
            }
        }
    }


    private List<VueSelectVO> teamList(List<BTeam> teamList) {
        List<VueSelectVO> selectVOList = new ArrayList<>();
        Map<Long, List<BTeam>> resGroupMap = teamList.stream().collect(Collectors.groupingBy(BTeam::getParentId));
        putChildrenList(selectVOList, resGroupMap, null, MenuUtil.DEF_PARENT_ID);
        return selectVOList;
    }


    private void putChildrenList(List<VueSelectVO> selectVOList, Map<Long, List<BTeam>> resGroupMap, VueSelectVO selectVO, Long parentId) {
        resGroupMap.getOrDefault(parentId, new ArrayList<>()).stream().sorted(Comparator.comparing(BTeam::getName)).forEach(resInfo -> {
            VueSelectVO vueSelectVO = VueSelectVO.makeDtl(resInfo.getName(), resInfo.getId());
            if (MenuUtil.DEF_PARENT_ID.equals(parentId)) {
                selectVOList.add(vueSelectVO);
            } else {
                selectVO.getChildren().add(vueSelectVO);
            }
            putChildrenList(selectVOList, resGroupMap, vueSelectVO, resInfo.getId());
        });
    }
}
