package com.sf.basic.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserAwardDTO;
import com.sf.basic.model.entity.SUserAward;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sf.basic.model.vo.user.UserAwardPageVo;

/**
 * <p>
 * 荣誉奖励档案表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
public interface SUserAwardMapper extends BaseMapper<SUserAward> {
    Page<UserAwardPageVo> listPage(QueryUserAwardDTO dto);
}
