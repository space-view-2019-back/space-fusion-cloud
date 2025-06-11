package com.ht.cloud.controller;


import com.ht.cloud.model.dto.exam.ExamUserAnswerDTO;
import com.ht.cloud.model.vo.exam.ExamRecordPaperVo;
import com.ht.cloud.service.IBExamAnswerRecordService;
import com.ht.cloud.service.IBExamRecordService;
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

/**
 * 考试答题管理控制器
 * @author chenpeihua
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "考试答题管理控制器", satellite = false)
@RequestMapping("/examAnswer")
public class ExamAnswerController {

    @Autowired
    private IBExamAnswerRecordService examAnswerRecordService;


    /**
     * 答题操作
     */
    @SatPermission(apiDesc = "答题操作", satellite = false)
    @PostMapping("/answer")
    public CommonResponse<?> answer(@Valid @RequestBody ExamUserAnswerDTO userAnswerDTO) {
        return examAnswerRecordService.answer(userAnswerDTO);
    }


}
