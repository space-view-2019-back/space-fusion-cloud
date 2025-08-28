package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.model.dto.exam.ExamUserAnswerDTO;
import com.ht.cloud.model.dto.exam.QueryExamAnswerRecordSortDTO;
import com.ht.cloud.model.entity.BExamAnswerRecord;
import com.ht.cloud.dao.mapper.BExamAnswerRecordMapper;
import com.ht.cloud.service.IBExamAnswerRecordService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.utils.ExamAnswerUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * <p>
 * 答题记录表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
@Service
public class BExamAnswerRecordServiceImpl extends ServiceImpl<BExamAnswerRecordMapper, BExamAnswerRecord> implements IBExamAnswerRecordService {

    @Autowired
    private BExamAnswerRecordMapper examAnswerRecordMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> answer(ExamUserAnswerDTO userAnswerDTO) {
        // 获取用户答题记录
        BExamAnswerRecord examAnswerRecord = this.lambdaQuery().eq(BExamAnswerRecord::getId, userAnswerDTO.getId()).one();
        if(examAnswerRecord == null){
            return CommonResponse.errorMsg("用户答题记录不存在！");
        }
        ExamQuestionTypeEnum type = userAnswerDTO.getType();
        String userAnswer = ExamAnswerUtil.makeAnswer(type, userAnswerDTO.getAnswerDTO());
        String correctAnswer = examAnswerRecord.getCorrectAnswer();
        boolean isCorrect = ExamAnswerUtil.checkAnswer(type, correctAnswer, userAnswer);
        boolean update = this.lambdaUpdate().eq(BExamAnswerRecord::getId, examAnswerRecord.getId())
                .set(BExamAnswerRecord::getUserAnswer, userAnswer)
                .set(BExamAnswerRecord::getIsCorrect, isCorrect)
                .set(BExamAnswerRecord::getUserScore, isCorrect ? examAnswerRecord.getScore() : BigDecimal.ZERO)
                .set(BExamAnswerRecord::getAnswerTime, LocalDateTime.now())
                .update();
        if(!update){
            throw new InvalidParamException("用户答题失败！");
        }
        return CommonResponse.success();
    }

    @Override
    public List<BExamAnswerRecord> listSort(QueryExamAnswerRecordSortDTO dto) {
        // 两个参数必须有一个不为空
        if(Objects.isNull(dto.getRecordId()) && CollectionUtil.isEmpty(dto.getRecordIdList())){
            throw new InvalidParamException("参数recordId和recordIdList不能同时为空！");
        }
        return examAnswerRecordMapper.listSort(dto);
    }
}
