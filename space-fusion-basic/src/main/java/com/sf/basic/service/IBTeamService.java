package com.sf.basic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.dto.team.QueryMemberListDTO;
import com.sf.basic.model.entity.BTeam;
import com.sf.core.model.bo.sys.QuerySystemDTO;
import com.sf.basic.model.vo.team.ShowTeamVo;
import com.sf.core.model.vo.VueSelectVO;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-09-13
 */
public interface IBTeamService extends IService<BTeam> {

    List<ShowTeamVo> teamlist(QuerySystemDTO systemDTO);

    void removeTeam(Long teamId);

    List<VueSelectVO> memberList(QueryMemberListDTO queryDTO);
}
