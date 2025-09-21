package com.ht.cloud.service;

import com.ht.cloud.model.dto.exam.QueryExamPaperQuestionSortDTO;
import com.ht.cloud.model.entity.BExamPaperQuestion;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.exam.ExamPaperQuestionVo;

import java.util.List;

/**
 * <p>
 * 试卷题目表 (冗余存储题目信息) 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface IBExamPaperQuestionService extends IService<BExamPaperQuestion> {
    List<ExamPaperQuestionVo> listSort(QueryExamPaperQuestionSortDTO dto);
}
