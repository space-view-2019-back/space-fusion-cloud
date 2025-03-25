package com.sf.basic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.dto.team.QueryTeamMemberDTO;
import com.sf.basic.model.entity.RTeamMember;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.vo.team.TeamMemberInfoVo;
import com.sf.core.model.vo.VueSelectVO;

import java.util.Collection;
import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-10-12
 */
public interface IRTeamMemberService extends IService<RTeamMember> {

    List<TeamMemberInfoVo> teamMemberList(QueryTeamMemberDTO teamMemberDTO);

    List<VueSelectVO> teamList(Long groupId);

    void addTeamMember(Collection<Long> userList, Long loginId, Long groupId);

    void addTeamLeaderMember(Collection<Long> userList, Long loginId, Long groupId);

    void removeTeamMember(Collection<Long> subtract, Long groupId);

    List<SUser> findOmdTeamUser(Long satelliteId);

    /**
     * 获取用户在当前卫星的全部项目组ID
     *
     * @param loginId
     * @return
     */
    List<Long> getMemberTeamIdList(Long loginId, Long satelliteId);
}
