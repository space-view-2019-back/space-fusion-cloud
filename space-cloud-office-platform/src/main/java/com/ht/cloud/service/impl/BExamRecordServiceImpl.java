package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.ht.cloud.model.entity.BExamPaper;
import com.ht.cloud.model.entity.BExamPaperQuestion;
import com.ht.cloud.model.entity.BExamRecord;
import com.ht.cloud.dao.mapper.BExamRecordMapper;
import com.ht.cloud.model.vo.exam.ExamRecordPaperQuestionVo;
import com.ht.cloud.model.vo.exam.ExamRecordPaperVo;
import com.ht.cloud.service.IBExamPaperQuestionService;
import com.ht.cloud.service.IBExamPaperService;
import com.ht.cloud.service.IBExamRecordService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 考试记录表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Service
public class BExamRecordServiceImpl extends ServiceImpl<BExamRecordMapper, BExamRecord> implements IBExamRecordService {

    @Autowired
    private IBExamPaperService examPaperService;

    @Autowired
    private IBExamPaperQuestionService examPaperQuestionService;

    @Override
    public CommonResponse<ExamRecordPaperVo> showRecordPaper(Long id) {
        // 查询记录
        BExamRecord examRecord = this.lambdaQuery().eq(BExamRecord::getId, id).one();
        if(Objects.isNull(examRecord)){
            return CommonResponse.error("考试记录不存在");
        }
        BExamPaper examPaper = examPaperService.lambdaQuery().eq(BExamPaper::getId, examRecord.getPaperId()).one();
        // 复制examPaper给ExamRecordPaperVo
        ExamRecordPaperVo examRecordPaperVo = new ExamRecordPaperVo();
        BeanUtil.copyProperties(examPaper, examRecordPaperVo);
        // 查询考卷问题
        List<BExamPaperQuestion> examPaperQuestionList = examPaperQuestionService.lambdaQuery().eq(BExamPaperQuestion::getPaperId, examPaper.getId()).list();
        List<ExamRecordPaperQuestionVo> questionList = new ArrayList<>();
        for (BExamPaperQuestion examPaperQuestion : examPaperQuestionList) {
            ExamRecordPaperQuestionVo examRecordPaperQuestionVo = new ExamRecordPaperQuestionVo();
            BeanUtil.copyProperties(examPaperQuestion, examRecordPaperQuestionVo);
            questionList.add(examRecordPaperQuestionVo);
        }
        examRecordPaperVo.setQuestionList(questionList);
        return CommonResponse.success(examRecordPaperVo);
    }
}
