package com.ht.cloud.service.impl;

import com.ht.cloud.model.entity.BExamPaperQuestion;
import com.ht.cloud.dao.mapper.BExamPaperQuestionMapper;
import com.ht.cloud.service.IBExamPaperQuestionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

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

}
