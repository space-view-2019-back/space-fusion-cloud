package com.ht.cloud.controller;


import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamAnswerRecordSortDTO;
import com.ht.cloud.model.dto.exam.QueryExamPaperDTO;
import com.ht.cloud.model.dto.exam.SaveExamPaperDTO;
import com.ht.cloud.model.dto.exam.SaveExamPaperSwitchStatusDTO;
import com.ht.cloud.model.entity.BExamAnswerRecord;
import com.ht.cloud.model.entity.BExamRecord;
import com.ht.cloud.model.entity.BExamTask;
import com.ht.cloud.model.vo.exam.ExamAnalysisQuestionVo;
import com.ht.cloud.model.vo.exam.ExamAnalysisVo;
import com.ht.cloud.model.vo.exam.ExamPaperPageVo;
import com.ht.cloud.model.vo.exam.ExamPaperShowBankVo;
import com.ht.cloud.service.IBExamAnswerRecordService;
import com.ht.cloud.service.IBExamPaperService;
import com.ht.cloud.service.IBExamRecordService;
import com.ht.cloud.service.IBExamTaskService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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

            // 获取所有选项

        });
        return null;
    }

}
