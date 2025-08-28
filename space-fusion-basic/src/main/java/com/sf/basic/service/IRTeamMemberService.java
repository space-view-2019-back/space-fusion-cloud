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

    void refreshPermission(RTeamMember teamMember);
}
