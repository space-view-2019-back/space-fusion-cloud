package com.ht.cloud.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamPaperDTO;
import com.ht.cloud.model.dto.exam.QueryExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamPaperDTO;
import com.ht.cloud.model.dto.exam.SaveExamPaperSwitchStatusDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankSwitchStatusDTO;
import com.ht.cloud.model.vo.exam.ExamPaperPageVo;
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
    public CommonResponse<List<ExamPaperShowBankVo>> listBankData(@RequestBody List<Long> bankIdList) {
        CommonResponse<List<ExamPaperShowBankVo>> commonResponse = examPaperService.listBankData(bankIdList);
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

    /**
     * 试卷启用禁用
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "题库启用禁用", satellite = false)
    @PostMapping("/switchStatus")
    public CommonResponse<?> switchStatus(@Valid @RequestBody SaveExamPaperSwitchStatusDTO dto) {
        CommonResponse<?> commonResponse = examPaperService.switchStatus(dto);
        return commonResponse;
    }

    /**
     * 试卷删除
     * @param id
     * @return
     */
    @SatPermission(apiDesc = "试卷删除", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestParam("id") Long id) {
        CommonResponse<?> commonResponse = examPaperService.deleteData(id);
        return commonResponse;
    }

    /**
     * 试卷列表
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "试卷列表", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<ExamPaperPageVo>> listPage(QueryExamPaperDTO dto) {
        CommonResponse<Page<ExamPaperPageVo>> commonResponse = examPaperService.listPage(dto);
        return commonResponse;
    }
}
