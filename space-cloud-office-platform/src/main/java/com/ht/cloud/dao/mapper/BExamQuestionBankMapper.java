package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamQuestionBankDTO;
import com.ht.cloud.model.dto.meeting.QueryMeetingDTO;
import com.ht.cloud.model.entity.BExamQuestionBank;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.exam.ExamQuestionBankPageVo;
import com.ht.cloud.model.vo.meeting.MeetingPageVo;

/**
 * <p>
 * 考试题库表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface BExamQuestionBankMapper extends BaseMapper<BExamQuestionBank> {
    Page<ExamQuestionBankPageVo> listPage(QueryExamQuestionBankDTO dto);
}
