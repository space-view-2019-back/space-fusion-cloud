package com.sf.basic.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.basic.model.entity.BTeam;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-09-13
 */
public interface BTeamMapper extends BaseMapper<BTeam> {

    List<BTeam> assignTeamList(@Param("loginId") Long loginId, @Param("systemId") Long systemId);
}
