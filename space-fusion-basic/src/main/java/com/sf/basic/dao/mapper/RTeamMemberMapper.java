package com.sf.basic.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.basic.model.entity.RTeamMember;
import com.sf.basic.model.entity.SUser;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-10-12
 */
public interface RTeamMemberMapper extends BaseMapper<RTeamMember> {

    List<SUser> getTeamUser(@Param("satelliteId") Long satelliteId, @Param("teamName") String teamName);

    RTeamMember getMemberTeam(@Param("loginId") Long loginId, @Param("satelliteId") String satelliteId);

}
