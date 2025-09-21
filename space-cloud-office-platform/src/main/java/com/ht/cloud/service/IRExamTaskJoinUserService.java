package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamUserDTO;
import com.ht.cloud.model.entity.RExamTaskJoinUser;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.exam.ExamUserPageVo;

/**
 * <p>
 * 参会人关联表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface IRExamTaskJoinUserService extends IService<RExamTaskJoinUser> {

    Page<ExamUserPageVo> listAllExamUserPage(QueryExamUserDTO dto);
}
