package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.dto.exam.QueryExamPaperQuestionSortDTO;
import com.ht.cloud.model.entity.BExamPaperQuestion;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.exam.ExamPaperQuestionVo;

import java.util.List;

/**
 * <p>
 * 试卷题目表 (冗余存储题目信息) Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface BExamPaperQuestionMapper extends BaseMapper<BExamPaperQuestion> {
    List<ExamPaperQuestionVo> listSort(QueryExamPaperQuestionSortDTO dto);
}
