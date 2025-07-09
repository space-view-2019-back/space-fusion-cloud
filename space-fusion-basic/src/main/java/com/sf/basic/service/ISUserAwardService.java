package com.sf.basic.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserAwardDTO;
import com.sf.basic.model.entity.SUserAward;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.vo.user.UserAwardPageVo;

/**
 * <p>
 * 荣誉奖励档案表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
public interface ISUserAwardService extends IService<SUserAward> {

    Page<UserAwardPageVo> listPage(QueryUserAwardDTO dto);
}
