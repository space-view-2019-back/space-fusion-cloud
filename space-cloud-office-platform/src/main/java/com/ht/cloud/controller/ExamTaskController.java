package com.ht.cloud.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.ExamRecordTypeEnum;
import com.ht.cloud.model.dto.exam.ExamSendMsgToUserDTO;
import com.ht.cloud.model.dto.exam.ExamStartDTO;
import com.ht.cloud.model.dto.exam.QueryExamPaperDTO;
import com.ht.cloud.model.dto.exam.QueryExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.QueryExamTaskDTO;
import com.ht.cloud.model.dto.exam.QueryExamTaskShowDTO;
import com.ht.cloud.model.dto.exam.QueryExamUserDTO;
import com.ht.cloud.model.dto.exam.SaveExamPaperDTO;
import com.ht.cloud.model.dto.exam.SaveExamPaperSwitchStatusDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankSwitchStatusDTO;
import com.ht.cloud.model.dto.exam.SaveExamTaskDTO;
import com.ht.cloud.model.dto.exam.SaveExamTaskSwitchStatusDTO;
import com.ht.cloud.model.dto.exam.SaveExamTaskUpdateIngDTO;
import com.ht.cloud.model.vo.exam.ExamDetailShowAfterSubmitVo;
import com.ht.cloud.model.vo.exam.ExamDetailShowVo;
import com.ht.cloud.model.vo.exam.ExamDetailVo;
import com.ht.cloud.model.vo.exam.ExamPaperPageVo;
import com.ht.cloud.model.vo.exam.ExamPaperShowBankVo;
import com.ht.cloud.model.vo.exam.ExamQuestionBankPageVo;
import com.ht.cloud.model.vo.exam.ExamTaskPageVo;
import com.ht.cloud.model.vo.exam.ExamTaskShowPageVo;
import com.ht.cloud.model.vo.exam.ExamTaskStartVo;
import com.ht.cloud.model.vo.exam.ExamUserPageVo;
import com.ht.cloud.service.IBExamPaperService;
import com.ht.cloud.service.IBExamRecordService;
import com.ht.cloud.service.IBExamTaskService;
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
 * 考试任务管理控制器
 * @author chenpeihua
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "考试任务管理控制器", satellite = false)
@RequestMapping("/examTask")
public class ExamTaskController {

    @Autowired
    private IBExamTaskService examTaskService;


    /**
     * 考试任务新增编辑
     * @return
     */
    @SatPermission(apiDesc = "考试任务新增编辑", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@Valid @RequestBody SaveExamTaskDTO dto) {
        CommonResponse<?> commonResponse = examTaskService.saveData(dto);
        return commonResponse;
    }

    /**
     * 进行中任务编辑
     */
    @SatPermission(apiDesc = "进行中任务编辑", satellite = false)
    @PostMapping("/updateIng")
    public CommonResponse<?> updateIng(@Valid @RequestBody SaveExamTaskUpdateIngDTO dto) {
        CommonResponse<?> commonResponse = examTaskService.updateIngData(dto);
        return commonResponse;
    }

    /**
     * 考试任务列表
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "考试任务列表", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<ExamTaskPageVo>> listPage(QueryExamTaskDTO dto) {
        CommonResponse<Page<ExamTaskPageVo>> commonResponse = examTaskService.listPage(dto);
        return commonResponse;
    }

    /**
     * 考试任务删除
     * @param id
     * @return
     */
    @SatPermission(apiDesc = "考试任务删除", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestParam("id") Long id) {
        CommonResponse<?> commonResponse = examTaskService.deleteData(id);
        return commonResponse;
    }

    /**
     * 考试任务撤回
     */
    @SatPermission(apiDesc = "考试任务撤回", satellite = false)
    @PostMapping("/withdraw")
    public CommonResponse<?> withdraw(@RequestParam("id") Long id) {
        CommonResponse<?> commonResponse = examTaskService.withdraw(id);
        return commonResponse;
    }

    /**
     * 考试状态切换
     */
    @SatPermission(apiDesc = "考试状态切换", satellite = false)
    @PostMapping("/switchStatus")
    public CommonResponse<?> switchStatus(@Valid @RequestBody SaveExamTaskSwitchStatusDTO dto) {
        CommonResponse<?> commonResponse = examTaskService.switchStatus(dto);
        return commonResponse;
    }

    /**
     * 我的考试任务列表
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "我的考试任务列表", satellite = false)
    @PostMapping("/listShowPage")
    public CommonResponse<Page<ExamTaskShowPageVo>> listShowPage(QueryExamTaskShowDTO dto) {
        CommonResponse<Page<ExamTaskShowPageVo>> commonResponse = examTaskService.listShowPage(dto);
        return commonResponse;
    }

    /**
     * 考试任务详情-不知道用户是否已考过的情况调用
     * @param id
     * @return
     */
    @SatPermission(apiDesc = "考试任务详情-不知道用户是否已考过的情况调用", satellite = false)
    @PostMapping("/detail")
    public CommonResponse<ExamDetailVo> detail(@RequestParam("id") Long id) {
        CommonResponse<ExamDetailVo> commonResponse = examTaskService.detail(id);
        return commonResponse;
    }

    /**
     * 考试任务详情-用户考过试的情况下调用
     * @param id
     * @return
     */
    @SatPermission(apiDesc = "考试任务详情-用户考过试的情况下调用", satellite = false)
    @PostMapping("/detailShow")
    public CommonResponse<ExamDetailShowVo> detailShow(@RequestParam("id") Long id) {
        CommonResponse<ExamDetailShowVo> commonResponse = examTaskService.detailShow(id);
        return commonResponse;
    }

    /**
     * 考试完之后的单个考试详情
     * @param recordId 考试记录id
     * @return
     */
    @SatPermission(apiDesc = "考试完之后的单个考试详情", satellite = false)
    @PostMapping("/detailShowAfterSubmit")
    public CommonResponse<ExamDetailShowAfterSubmitVo> detailShowAfterSubmit(@RequestParam("recordId") Long recordId) {
        CommonResponse<ExamDetailShowAfterSubmitVo> commonResponse = examTaskService.detailShowAfterSubmit(recordId);
        return commonResponse;
    }

    /**
     * 开始考试
     */
    @SatPermission(apiDesc = "开始考试", satellite = false)
    @PostMapping("/startExam")
    public CommonResponse<ExamTaskStartVo> startExam(@Valid @RequestBody ExamStartDTO dto) {
        CommonResponse<ExamTaskStartVo> commonResponse = examTaskService.startExam(dto);
        return commonResponse;
    }

    /**
     * 发布考试任务
     */
    @SatPermission(apiDesc = "发布考试任务", satellite = false)
    @PostMapping("/publish")
    public CommonResponse<?> publish(@RequestParam("id") Long id) {
        CommonResponse<?> commonResponse = examTaskService.publish(id);
        return commonResponse;
    }

    /**
     * 查看全部考试人员
     */
    @SatPermission(apiDesc = "查看全部考试人员", satellite = false)
    @PostMapping("/listAllExamUser")
    public CommonResponse<Page<ExamUserPageVo>> listAllExamUser(@Valid @RequestBody QueryExamUserDTO dto) {
        CommonResponse<Page<ExamUserPageVo>> commonResponse = examTaskService.listAllExamUserPage(dto);
        return commonResponse;
    }

    /**
     * 给考试人员补发送消息
     */
    @SatPermission(apiDesc = "给考试人员补发送消息", satellite = false)
    @PostMapping("/reSendMsgToExamUser")
    public CommonResponse<?> reSendMsgToExamUser(@Valid @RequestBody ExamSendMsgToUserDTO dto) {
        CommonResponse<?> commonResponse = examTaskService.reSendMsgToExamUser(dto);
        return commonResponse;
    }

}
