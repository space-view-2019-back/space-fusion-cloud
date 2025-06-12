package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamUserDTO;
import com.ht.cloud.model.entity.RExamTaskJoinUser;
import com.ht.cloud.dao.mapper.RExamTaskJoinUserMapper;
import com.ht.cloud.model.vo.exam.ExamUserPageVo;
import com.ht.cloud.service.IRExamTaskJoinUserService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 参会人关联表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Service
public class RExamTaskJoinUserServiceImpl extends ServiceImpl<RExamTaskJoinUserMapper, RExamTaskJoinUser> implements IRExamTaskJoinUserService {

    @Autowired
    private RExamTaskJoinUserMapper examTaskJoinUserMapper;

    @Override
    public Page<ExamUserPageVo> listAllExamUserPage(QueryExamUserDTO dto) {
        return examTaskJoinUserMapper.listAllExamUserPage(dto);
    }
}
