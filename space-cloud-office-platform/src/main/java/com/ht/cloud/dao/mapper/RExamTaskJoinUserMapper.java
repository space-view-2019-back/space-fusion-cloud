package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamUserDTO;
import com.ht.cloud.model.entity.RExamTaskJoinUser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.exam.ExamUserPageVo;

/**
 * <p>
 * 参会人关联表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface RExamTaskJoinUserMapper extends BaseMapper<RExamTaskJoinUser> {
    Page<ExamUserPageVo> listAllExamUserPage(QueryExamUserDTO dto);
}
