package com.ht.cloud.controller;


import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.enums.ExamQuestionTypeEnum;
import com.ht.cloud.model.dto.exam.QueryExamAnswerRecordSortDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionOptionDTO;
import com.ht.cloud.model.entity.BExamAnswerRecord;
import com.ht.cloud.model.entity.BExamRecord;
import com.ht.cloud.model.entity.BExamTask;
import com.ht.cloud.model.vo.exam.ExamAnalysisOptionVo;
import com.ht.cloud.model.vo.exam.ExamAnalysisQuestionVo;
import com.ht.cloud.model.vo.exam.ExamAnalysisVo;
import com.ht.cloud.service.IBExamAnswerRecordService;
import com.ht.cloud.service.IBExamPaperService;
import com.ht.cloud.service.IBExamRecordService;
import com.ht.cloud.service.IBExamTaskService;
import com.ht.cloud.utils.ExamAnswerUtil;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 考试统计管理控制器
 * @author chenpeihua
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "考试统计管理控制器", satellite = false)
@RequestMapping("/examReport")
public class ExamReportController {

    @Autowired
    private IBExamTaskService examTaskService;

    @Autowired
    private IBExamRecordService examRecordService;

    @Autowired
    private IBExamAnswerRecordService examAnswerRecordService;

    @Autowired
    private IBExamPaperService examPaperService;

    /**
     * 任务问题分析
     * @return
     */
    @SatPermission(apiDesc = "任务问题分析", satellite = false)
    @PostMapping("/questionAnalysisReport")
    public CommonResponse<ExamAnalysisVo> questionAnalysis(@RequestParam(name = "taskId") Long taskId) {
        // 查询考试任务
        BExamTask examTask = examTaskService.lambdaQuery().eq(BExamTask::getId, taskId).one();
        if(Objects.isNull(examTask)){
            throw new InvalidParamException("考试任务不存在");
        }
        ExamAnalysisVo examAnalysisVo = new ExamAnalysisVo();
        examAnalysisVo.setTaskTitle(examTask.getTitle());
        // 查询所有考试记录
        List<BExamRecord> examRecordList = examRecordService.lambdaQuery().eq(BExamRecord::getExamTaskId, taskId).list();
        if(CollectionUtil.isEmpty(examRecordList)){
            return CommonResponse.error("当前考试任务没有考试记录！");
        }
        List<Long> recordIdList = examRecordList.stream().map(BExamRecord::getId).toList();
        List<ExamAnalysisQuestionVo> analysisQuestionVoList = new ArrayList<>();
        // 查询所有的回答内容
        QueryExamAnswerRecordSortDTO queryExamAnswerRecordSortDTO = new QueryExamAnswerRecordSortDTO();
        queryExamAnswerRecordSortDTO.setRecordIdList(recordIdList);
        List<BExamAnswerRecord> examAnswerRecordList = examAnswerRecordService.listSort(queryExamAnswerRecordSortDTO);
        // 按照试卷题目id分组处理
        Map<Long, List<BExamAnswerRecord>> paperQuestionIdListMap = examAnswerRecordList.stream().collect(Collectors.groupingBy(BExamAnswerRecord::getPaperQuestionId));
        // forEach
        paperQuestionIdListMap.forEach((paperQuestionId, examAnswerRecordListIn) -> {
            ExamAnalysisQuestionVo analysisQuestionVo = new ExamAnalysisQuestionVo();
            // 获取考试题目
            BExamAnswerRecord examAnswerRecord = examAnswerRecordListIn.stream().findFirst().get();
            analysisQuestionVo.setQuestionType(examAnswerRecord.getType());
            analysisQuestionVo.setTitle(examAnswerRecord.getTitle());
            analysisQuestionVo.setCorrectAnswer(examAnswerRecord.getCorrectAnswer());
            analysisQuestionVo.setAnalysis(examAnswerRecord.getAnalysis());

            // 获取选项，转换选项
            String options = examAnswerRecord.getOptions();
            // 判断单选和判断类型
            if(examAnswerRecord.getType() == ExamQuestionTypeEnum.SINGLE_CHOICE || examAnswerRecord.getType() == ExamQuestionTypeEnum.JUDGMENT){
                List<SaveExamQuestionOptionDTO>  saveExamQuestionOptionDTOList = ExamAnswerUtil.parseOptions(examAnswerRecord.getType(), options);
                // 开始统计单选判断的数据
                if(CollectionUtil.isNotEmpty(saveExamQuestionOptionDTOList)){
                    // 单选和判断
                    List<ExamAnalysisOptionVo> analysisOptionVoList = new ArrayList<>();
                    for (SaveExamQuestionOptionDTO saveExamQuestionOptionDTO : saveExamQuestionOptionDTOList) {
                        ExamAnalysisOptionVo analysisOptionVo = new ExamAnalysisOptionVo();
                        analysisOptionVo.setOptionKey(saveExamQuestionOptionDTO.getKey());
                        analysisOptionVo.setOptionValue(saveExamQuestionOptionDTO.getValue());
                        long count = examAnswerRecordListIn.stream().filter(examAnswerRecordIn -> examAnswerRecordIn.getUserAnswer().equals(saveExamQuestionOptionDTO.getKey())).count();
                        // 统计选择这一选项的数量
                        analysisOptionVo.setCount(count);
                        // 计算百分比
                        BigDecimal percentage = BigDecimal.ZERO;
                        if(examAnswerRecordListIn.size() != 0) {
                            percentage = new BigDecimal(analysisOptionVo.getCount()).divide(new BigDecimal(examAnswerRecordListIn.size()), 2, RoundingMode.HALF_UP);
                        }
                        analysisOptionVo.setPercentage(percentage);
                        analysisOptionVoList.add(analysisOptionVo);
                    }
                    analysisQuestionVo.setAnalysisOptionVoList(analysisOptionVoList);
                }
            }else if(examAnswerRecord.getType() == ExamQuestionTypeEnum.MULTIPLE_CHOICE){ // 判断多选类型
                List<SaveExamQuestionOptionDTO>  saveExamQuestionOptionDTOList = ExamAnswerUtil.parseOptions(examAnswerRecord.getType(), options);
                // 开始统计单选判断的数据
                if(CollectionUtil.isNotEmpty(saveExamQuestionOptionDTOList)){
                    // 多选
                    List<ExamAnalysisOptionVo> analysisOptionVoList = new ArrayList<>();
                    for (SaveExamQuestionOptionDTO saveExamQuestionOptionDTO : saveExamQuestionOptionDTOList) {
                        ExamAnalysisOptionVo analysisOptionVo = new ExamAnalysisOptionVo();
                        analysisOptionVo.setOptionKey(saveExamQuestionOptionDTO.getKey());
                        analysisOptionVo.setOptionValue(saveExamQuestionOptionDTO.getValue());
                        long count = examAnswerRecordListIn.stream().filter(examAnswerRecordIn -> examAnswerRecordIn.getUserAnswer().contains(saveExamQuestionOptionDTO.getKey())).count();
                        // 统计选择这一选项的数量
                        analysisOptionVo.setCount(count);
                        // 计算百分比
                        BigDecimal percentage = BigDecimal.ZERO;
                        if(examAnswerRecordListIn.size() != 0) {
                            percentage = new BigDecimal(analysisOptionVo.getCount()).divide(new BigDecimal(examAnswerRecordListIn.size()), 2, RoundingMode.HALF_UP);
                        }
                        analysisOptionVo.setPercentage(percentage);
                        analysisOptionVoList.add(analysisOptionVo);
                    }
                    analysisQuestionVo.setAnalysisOptionVoList(analysisOptionVoList);
                }
            }
            // 总数
            long totalCount = examAnswerRecordListIn.size();
            // 正确总数
            long correctCount = examAnswerRecordListIn.stream().filter(BExamAnswerRecord::getIsCorrect).count();
            // 错误总数
            long errorCount = examAnswerRecordListIn.stream().filter(bExamAnswerRecord -> !bExamAnswerRecord.getIsCorrect()).count();
            // 正确率
            BigDecimal correctRate = BigDecimal.ZERO;
            if(totalCount != 0) {
                correctRate = new BigDecimal(correctCount).divide(new BigDecimal(totalCount), 2, RoundingMode.HALF_UP);
            }
            analysisQuestionVo.setCorrectRate(correctRate);
            // 错误率
            BigDecimal errorRate = BigDecimal.ZERO;
            if(totalCount != 0) {
                errorRate = new BigDecimal(errorCount).divide(new BigDecimal(totalCount), 2, RoundingMode.HALF_UP);
            }
            analysisQuestionVo.setErrorRate(errorRate);
            // 正确人数
            long correctUserCount = examAnswerRecordListIn.stream().filter(BExamAnswerRecord::getIsCorrect).map(BExamAnswerRecord::getUserId).distinct().count();
            analysisQuestionVo.setCorrectUserCount(correctUserCount);
            // 错误人数
            long errorUserCount = examAnswerRecordListIn.stream().filter(bExamAnswerRecord -> !bExamAnswerRecord.getIsCorrect()).map(BExamAnswerRecord::getUserId).distinct().count();
            analysisQuestionVo.setErrorUserCount(errorUserCount);

            analysisQuestionVoList.add(analysisQuestionVo);
        });
        examAnalysisVo.setAnalysisQuestionVoList(analysisQuestionVoList);
        return CommonResponse.success(examAnalysisVo);
    }

}
