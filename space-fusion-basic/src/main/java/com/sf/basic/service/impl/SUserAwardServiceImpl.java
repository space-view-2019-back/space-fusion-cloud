package com.sf.basic.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.basic.model.dto.user.QueryUserAwardDTO;
import com.sf.basic.model.entity.SUser;
import com.sf.basic.model.entity.SUserAward;
import com.sf.basic.dao.mapper.SUserAwardMapper;
import com.sf.basic.model.vo.user.UserAwardPageVo;
import com.sf.basic.service.ISUserAwardService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.service.ISUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 荣誉奖励档案表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-25
 */
@Service
public class SUserAwardServiceImpl extends ServiceImpl<SUserAwardMapper, SUserAward> implements ISUserAwardService {

    @Autowired
    private ISUserService userService;

    @Autowired
    private SUserAwardMapper userAwardMapper;

    @Override
    public Page<UserAwardPageVo> listPage(QueryUserAwardDTO dto) {
        return userAwardMapper.listPage(dto);
    }
}
