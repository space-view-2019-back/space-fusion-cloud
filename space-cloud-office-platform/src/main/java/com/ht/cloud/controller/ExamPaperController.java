package com.ht.cloud.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamPaperDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankSwitchStatusDTO;
import com.ht.cloud.model.vo.exam.ExamPaperShowBankVo;
import com.ht.cloud.model.vo.exam.ExamQuestionBankPageVo;
import com.ht.cloud.service.IBExamPaperQuestionService;
import com.ht.cloud.service.IBExamPaperService;
import com.ht.cloud.service.IBExamQuestionBankService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 考试试卷管理控制器
 * @author chenpeihua
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "考试试卷管理控制器", satellite = false)
@RequestMapping("/examPaper")
public class ExamPaperController {

    @Autowired
    private IBExamPaperService examPaperService;

    /**
     * 添加试卷-展示题库列表
     * @return
     */
    @SatPermission(apiDesc = "添加试卷-展示题库列表", satellite = false)
    @PostMapping("/listBankData")
    public CommonResponse<List<ExamPaperShowBankVo>> listBankData() {
        CommonResponse<List<ExamPaperShowBankVo>> commonResponse = examPaperService.listBankData();
        return commonResponse;
    }


    /**
     * 试卷新增编辑
     * @return
     */
    @SatPermission(apiDesc = "试卷新增编辑", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@Valid @RequestBody SaveExamPaperDTO dto) {
        CommonResponse<?> commonResponse = examPaperService.saveData(dto);
        return commonResponse;
    }


}
