package com.ht.cloud.service.impl;

import com.ht.cloud.model.dto.exam.QueryExamPaperQuestionSortDTO;
import com.ht.cloud.model.entity.BExamPaperQuestion;
import com.ht.cloud.dao.mapper.BExamPaperQuestionMapper;
import com.ht.cloud.model.vo.exam.ExamPaperQuestionVo;
import com.ht.cloud.service.IBExamPaperQuestionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 试卷题目表 (冗余存储题目信息) 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Service
public class BExamPaperQuestionServiceImpl extends ServiceImpl<BExamPaperQuestionMapper, BExamPaperQuestion> implements IBExamPaperQuestionService {

    @Autowired
    private BExamPaperQuestionMapper examPaperQuestionMapper;

    public List<ExamPaperQuestionVo> listSort(QueryExamPaperQuestionSortDTO dto){
        return examPaperQuestionMapper.listSort(dto);
    }
}
