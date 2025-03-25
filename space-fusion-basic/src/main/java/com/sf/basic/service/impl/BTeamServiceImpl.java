package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.dao.mapper.BTeamMapper;
import com.sf.basic.model.dto.team.QueryMemberListDTO;
import com.sf.basic.model.entity.BTeam;
import com.sf.basic.model.entity.RTeamMember;
import com.sf.basic.model.entity.RTeamPermission;
import com.sf.core.model.bo.sys.QuerySystemDTO;
import com.sf.basic.model.vo.team.ShowTeamVo;
import com.sf.basic.service.IBTeamService;
import com.sf.basic.service.IRTeamMemberService;
import com.sf.basic.service.IRTeamPermissionService;
import com.sf.basic.service.ISUserService;
import com.sf.basic.utils.MenuUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.vo.VueSelectVO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.CommonUtil;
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
 * @since 2024-09-13
 */
@Service
public class BTeamServiceImpl extends ServiceImpl<BTeamMapper, BTeam> implements IBTeamService {

    @Autowired
    private ISUserService userService;

    @Autowired
    private BTeamMapper teamMapper;
    @Autowired
    private IRTeamMemberService teamMemberService;
    @Autowired
    private IRTeamPermissionService teamPermissionService;

    @Override
    public List<ShowTeamVo> teamlist(QuerySystemDTO systemDTO) {
        // 普通成员，只可以查看当前参与的项目组
        List<BTeam> projectGroupList = teamMapper.assignTeamList(SpaceFusionStpUtil.isCommonUser() ? SpaceFusionStpUtil.getLoginId() : null, systemDTO.getSystemId());
        Set<Long> userSet = projectGroupList.stream().map(BTeam::transLeaderIdList).flatMap(List::stream)
                .collect(Collectors.toSet());

        Map<Long, UserBasicInfoVo> basicInfoVoMap = userService.basicInfoMap(userSet);

        return projectGroupList.stream().map(item -> {
            ShowTeamVo showTeamVo = ShowTeamVo.makeVo(item);
            showTeamVo.setChiefDesignerList(item.transLeaderIdList().stream().map(userId -> basicInfoVoMap.get(userId)).collect(Collectors.toList()));
            return showTeamVo;
        }).collect(Collectors.toList());
    }

    @Override
    public void removeTeam(Long teamId) {
        removeById(teamId);
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            // 组员和组员的权限删除
            List<Long> subMemberList = teamMemberService.lambdaQuery().select(RTeamMember::getId)
                    .eq(RTeamMember::getTeamId, teamId).eq(RTeamMember::isLeader, Boolean.FALSE).list().stream().map(RTeamMember::getId).collect(Collectors.toList());
            if (CollectionUtil.isNotEmpty(subMemberList)) {
                teamMemberService.removeByIds(subMemberList);
                teamPermissionService.lambdaUpdate().in(RTeamPermission::getSubjectId, subMemberList).remove();
            }
            // 组长和组长的权限删除
            teamPermissionService.lambdaUpdate().in(RTeamPermission::getSubjectId, teamId).remove();
            teamMemberService.lambdaUpdate().eq(RTeamMember::getTeamId, teamId).eq(RTeamMember::isLeader, Boolean.TRUE).remove();

            // 子组递归删除
            List<BTeam> subTeamList = lambdaQuery().select(BTeam::getId).eq(BTeam::getParentId, teamId).list();
            if (CollectionUtil.isNotEmpty(subTeamList)) {
                subTeamList.forEach(item -> {
                    removeById(item.getId());
                });
            }
        });
    }

    /**
     * @param queryDTO
     * @return
     */
    @Override
    public List<VueSelectVO> memberList(QueryMemberListDTO queryDTO) {
        List<VueSelectVO> vueSelectVOList = new ArrayList<>();
        BTeam team = lambdaQuery().eq(BTeam::getParentId, MenuUtil.DEF_PARENT_ID)
                .eq(BTeam::getSystemId, queryDTO.getSystemId())
                .like(BTeam::getSatelliteIds, CommonUtil.getSatelliteReg(queryDTO.getSatelliteId())).one();
        if (ObjectUtil.isNotNull(team)) {
            Map<Long, List<BTeam>> teamGroup = lambdaQuery().eq(BTeam::getGroupId, team.getGroupId()).list().stream().collect(Collectors.groupingBy(BTeam::getParentId));
            Map<Long, List<RTeamMember>> teamMemberGroup = teamMemberService.lambdaQuery().eq(RTeamMember::getGroupId, team.getGroupId()).list().stream().collect(Collectors.groupingBy(RTeamMember::getTeamId));
            Map<Long, UserBasicInfoVo> basicInfoVoMap = userService.basicInfoMap(List.of());
            putChildrenList(vueSelectVOList, teamGroup, teamMemberGroup, basicInfoVoMap, null, MenuUtil.DEF_PARENT_ID);
        }
        return vueSelectVOList;
    }

    private void putChildrenList(List<VueSelectVO> selectVOList, Map<Long, List<BTeam>> teamGroup, Map<Long, List<RTeamMember>> teamMemberGroup, Map<Long, UserBasicInfoVo> basicInfoVoMap, VueSelectVO selectVO, Long parentId) {
        teamGroup.getOrDefault(parentId, new ArrayList<>()).stream().sorted(Comparator.comparing(BTeam::getName)).forEach(teamInfo -> {
            VueSelectVO vueSelectVO = VueSelectVO.makeDtl(teamInfo.getName(), teamInfo.getId());
            List<VueSelectVO> nextList;
            if (MenuUtil.DEF_PARENT_ID.equals(parentId)) {
                nextList = selectVOList;
                selectVOList.add(vueSelectVO);
            } else {
                selectVO.getChildren().add(vueSelectVO);
                nextList = vueSelectVO.getChildren();
            }
            teamMemberGroup.getOrDefault(parentId, new ArrayList<>()).stream().forEach(memberInfo -> {
                nextList.add(VueSelectVO.makeVo(basicInfoVoMap.get(memberInfo.getUserId()).getNickname(), memberInfo.getUserId()));
            });
            putChildrenList(nextList, teamGroup, teamMemberGroup, basicInfoVoMap, vueSelectVO, teamInfo.getId());
        });

    }

}
