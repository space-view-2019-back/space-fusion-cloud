package com.ht.cloud.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankSwitchStatusDTO;
import com.ht.cloud.model.vo.exam.ExamQuestionBankPageVo;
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

/**
 * 考试题库管理控制器
 * @author chenpeihua
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "考试题库管理控制器", satellite = false)
@RequestMapping("/examQuestionBank")
public class ExamQuestionBankController {

    @Autowired
    private IBExamQuestionBankService examQuestionBankService;

    /**
     * 题库新增编辑
     * @param saveExamQuestionBankDTO
     * @return
     */
    @SatPermission(apiDesc = "题库新增编辑", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@Valid @RequestBody SaveExamQuestionBankDTO saveExamQuestionBankDTO) {
        CommonResponse<?> commonResponse = examQuestionBankService.saveData(saveExamQuestionBankDTO);
        return commonResponse;
    }

    /**
     * 题库删除
     * @param id
     * @return
     */
    @SatPermission(apiDesc = "题库删除", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestParam("id") Long id) {
        CommonResponse<?> commonResponse = examQuestionBankService.deleteData(id);
        return commonResponse;
    }

    /**
     * 题库列表
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "题库列表", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<ExamQuestionBankPageVo>> listPage(QueryExamQuestionBankDTO dto) {
        CommonResponse<Page<ExamQuestionBankPageVo>> commonResponse = examQuestionBankService.listPage(dto);
        return commonResponse;
    }

    /**
     * 题库启用禁用
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "题库启用禁用", satellite = false)
    @PostMapping("/switchStatus")
    public CommonResponse<?> switchStatus(@Valid @RequestBody SaveExamQuestionBankSwitchStatusDTO dto) {
        CommonResponse<?> commonResponse = examQuestionBankService.switchStatus(dto);
        return commonResponse;
    }
}
