package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.dao.mapper.RTeamMemberMapper;
import com.sf.basic.model.dto.team.QueryTeamMemberDTO;
import com.sf.basic.model.entity.BTeam;
import com.sf.basic.model.entity.RTeamMember;
import com.sf.basic.model.vo.team.TeamMemberInfoVo;
import com.sf.basic.service.IBDeptService;
import com.sf.basic.service.IBTeamService;
import com.sf.basic.service.IRTeamMemberService;
import com.sf.basic.service.ISUserService;
import com.sf.basic.utils.MenuUtil;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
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
    private IBDeptService deptService;

    @Autowired
    private IBTeamService teamService;

    @Override
    public List<TeamMemberInfoVo> teamMemberList(QueryTeamMemberDTO teamMemberDTO) {
        Map<Long, UserBasicInfoVo> basicInfoVoMap = userService.basicInfoMapAll(null);
        Map<Long,String> deptMap = deptService.deptMap();
        Long queryTeamId = teamMemberDTO.getTeamId();

        if(ObjectUtil.isNull(teamMemberDTO.getTeamId())){
            BTeam team =  teamService.lambdaQuery().eq(BTeam::getSystemId,teamMemberDTO.getSystemId()).eq(BTeam::getLevel, SfCoreSystemGlobalConstant.TOP_LEVEL)
                    .one();
            queryTeamId = team.getId();
        }
        List<TeamMemberInfoVo> memberVoList = new ArrayList<>();

        List<TeamMemberInfoVo> teamMemberVoList = lambdaQuery().eq(RTeamMember::getGroupId, queryTeamId).list()
                .stream().map(item -> {
                    if (item.isUserFlag()) {
                        return TeamMemberInfoVo.makeMemberVo(basicInfoVoMap.get(item.getRefId()), item);
                    }
                    return TeamMemberInfoVo.makeDeptVo(deptMap.get(item.getRefId()), item);
                }).sorted(Comparator.comparing(TeamMemberInfoVo::getPermissionType)).collect(Collectors.toList());

        List<TeamMemberInfoVo> teamVoList = teamService.lambdaQuery().eq(BTeam::getParentId, queryTeamId).list()
                .stream().map(item -> TeamMemberInfoVo.makeTeamVo(item, new ArrayList<>())).sorted(Comparator.comparing(TeamMemberInfoVo::getPermissionType)).collect(Collectors.toList());

        if(CollectionUtil.isNotEmpty(teamVoList)){
            memberVoList.addAll(teamVoList);
        }
        if(CollectionUtil.isNotEmpty(teamMemberVoList)){
            memberVoList.addAll(teamMemberVoList);
        }
        return memberVoList;
    }

    @Override
    public void refreshPermission(RTeamMember teamMember) {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            if (teamMember.isUserFlag()) {
                userService.refreshPermission(teamMember.getRefId());
            } else {
                deptService.getDeptIdEmployeesInfo(List.of(teamMember.getRefId())).get(teamMember.getRefId())
                        .forEach(userBasicInfoVo -> {
                            userService.refreshPermission(userBasicInfoVo.getId());
                        });
            }
        });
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
