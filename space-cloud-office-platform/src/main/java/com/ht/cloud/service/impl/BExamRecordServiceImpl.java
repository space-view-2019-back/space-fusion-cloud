package com.ht.cloud.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.enums.ExamRecordStatusEnum;
import com.ht.cloud.enums.ExamTaskNotifyStatusEnum;
import com.ht.cloud.enums.ExamTaskNotifyTypeEnum;
import com.ht.cloud.model.dto.exam.QueryExamAnswerRecordSortDTO;
import com.ht.cloud.model.entity.BExamAnswerRecord;
import com.ht.cloud.model.entity.BExamPaper;
import com.ht.cloud.model.entity.BExamPaperQuestion;
import com.ht.cloud.model.entity.BExamRecord;
import com.ht.cloud.dao.mapper.BExamRecordMapper;
import com.ht.cloud.model.entity.BExamTaskNotify;
import com.ht.cloud.model.vo.exam.ExamRecordPaperVo;
import com.ht.cloud.model.vo.exam.ExamRecordUserAnswerVo;
import com.ht.cloud.service.IBExamAnswerRecordService;
import com.ht.cloud.service.IBExamPaperQuestionService;
import com.ht.cloud.service.IBExamPaperService;
import com.ht.cloud.service.IBExamRecordService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBExamTaskNotifyService;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import org.jetbrains.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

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

    @Autowired
    private IBExamAnswerRecordService examAnswerRecordService;

    @Autowired
    private IBExamTaskNotifyService examTaskNotifyService;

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
        examRecordPaperVo.setExamRecordId(examRecord.getId());
        // 查询答题
        QueryExamAnswerRecordSortDTO queryExamAnswerRecordSortDTO = new QueryExamAnswerRecordSortDTO();
        queryExamAnswerRecordSortDTO.setRecordId(id);
        queryExamAnswerRecordSortDTO.setCurrent(1);
        queryExamAnswerRecordSortDTO.setSize(Long.MAX_VALUE);
        List<BExamAnswerRecord> examAnswerRecordList = examAnswerRecordService.listSort(queryExamAnswerRecordSortDTO);
        List<ExamRecordUserAnswerVo> questionList = new ArrayList<>();
        for (BExamAnswerRecord examAnswerRecord : examAnswerRecordList) {
            ExamRecordUserAnswerVo examRecordUserAnswerVo = new ExamRecordUserAnswerVo();
            BeanUtil.copyProperties(examAnswerRecord, examRecordUserAnswerVo);
            // 如果当前是填空题，统计当前空格数量
            if(examAnswerRecord.getType() == ExamQuestionTypeEnum.FILL_BLANK){
                String correctAnswer = examAnswerRecord.getCorrectAnswer();
                List<String> correctAnswerList = JacksonUtil.jsonToList(correctAnswer, String.class);
                examRecordUserAnswerVo.setFillBlankGridNum(correctAnswerList.size());
            }
            questionList.add(examRecordUserAnswerVo);
        }
        examRecordPaperVo.setQuestionList(questionList);
        examRecordPaperVo.setUserExamStartTime(examRecord.getStartTime());
        return CommonResponse.success(examRecordPaperVo);
    }

    @Override
    public CommonResponse<?> submitPaper(Long id) {
        BExamRecord examRecord = this.lambdaQuery().eq(BExamRecord::getId, id).one();
        if(Objects.isNull(examRecord)){
            return CommonResponse.error("考试记录不存在");
        }
        if(examRecord.getStatus() == ExamRecordStatusEnum.SUBMIT){
            return CommonResponse.error("考试记录已提交");
        }
        // 校验是否已经超时
        if(examRecord.getMaxSubmitTime().isBefore(LocalDateTime.now())){
            return CommonResponse.error("考试已超时！");
        }
        CommonResponse<?> commonResponse = calcAndUpdateExamScore(examRecord);
        if(!commonResponse.isStatus()){
            return commonResponse;
        }
        return CommonResponse.success();
    }

    public CommonResponse<?> calcAndUpdateExamScore(BExamRecord examRecord) {
        // 统计所有用户答题获得的分数
        List<BExamAnswerRecord> examAnswerRecordList = examAnswerRecordService.lambdaQuery().eq(BExamAnswerRecord::getRecordId, examRecord.getId()).list();
        BigDecimal userTotalScore = examAnswerRecordList.stream()
                .map(BExamAnswerRecord::getUserScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        // 统计题目总数
        Long totalQuestion = examAnswerRecordList.stream().count();

        // 统计正确数量
        Long correctCount = examAnswerRecordList.stream().filter(BExamAnswerRecord::getIsCorrect).count();

        // 计算错题数量
        Long wrongCount = totalQuestion - correctCount;

        LocalDateTime now = LocalDateTime.now();
        // 计算耗时分钟
        Integer durationInt = now.getMinute() - examRecord.getStartTime().getSecond();
        Long duration = durationInt.longValue();

        // 是否通过考试
        BigDecimal passScore = examRecord.getPassScore();
        boolean whetherPass = userTotalScore.compareTo(passScore) >= 0;

        // 更新考试记录
        boolean update = this.lambdaUpdate().eq(BExamRecord::getId, examRecord.getId()).eq(BExamRecord::getStatus, ExamRecordStatusEnum.ING)
                .set(BExamRecord::getStatus, ExamRecordStatusEnum.SUBMIT)
                .set(BExamRecord::getSubmitTime, now)
                .set(BExamRecord::getDuration, duration)
                .set(BExamRecord::getUserScore, userTotalScore)
                .set(BExamRecord::getCorrectCount, correctCount)
                .set(BExamRecord::getWrongCount, wrongCount)
                .set(BExamRecord::getWhetherPass, whetherPass)
                .set(BExamRecord::getSystemRemark, examRecord.getSystemRemark()).update();
        if(!update){
            return CommonResponse.error("考试记录提交失败");
        }
        // 删除未通知的提前通知准备结束记录
        examTaskNotifyService.lambdaUpdate().eq(BExamTaskNotify::getRecordId, examRecord.getId())
                .eq(BExamTaskNotify::getNotifyType, ExamTaskNotifyTypeEnum.BEFORE_END)
                .eq(BExamTaskNotify::getStatus, ExamTaskNotifyStatusEnum.NOT_NOTIFY)
                .remove();
        return CommonResponse.success();
    }
}
