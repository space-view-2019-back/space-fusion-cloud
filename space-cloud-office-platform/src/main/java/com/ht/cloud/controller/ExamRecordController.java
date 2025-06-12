package com.ht.cloud.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.ExamRecordStatusEnum;
import com.ht.cloud.model.dto.exam.QueryExamTaskDTO;
import com.ht.cloud.model.dto.exam.QueryExamTaskShowDTO;
import com.ht.cloud.model.dto.exam.SaveExamTaskDTO;
import com.ht.cloud.model.dto.exam.SaveExamTaskSwitchStatusDTO;
import com.ht.cloud.model.dto.exam.SaveExamTaskUpdateIngDTO;
import com.ht.cloud.model.entity.BExamRecord;
import com.ht.cloud.model.vo.exam.ExamRecordPaperVo;
import com.ht.cloud.model.vo.exam.ExamTaskPageVo;
import com.ht.cloud.model.vo.exam.ExamTaskShowPageVo;
import com.ht.cloud.model.vo.exam.ExamTaskStartVo;
import com.ht.cloud.service.IBExamRecordService;
import com.ht.cloud.service.IBExamTaskService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 考试记录管理控制器
 * @author chenpeihua
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "考试记录管理控制器", satellite = false)
@RequestMapping("/examRecord")
public class ExamRecordController {

    @Autowired
    private IBExamRecordService examRecordService;

    /**
     * 查看试卷-开始考试之后调用
     * @param id
     * @return
     */
    @SatPermission(apiDesc = "查看试卷-开始考试之后调用", satellite = false)
    @PostMapping("/showRecordPaper")
    public CommonResponse<ExamRecordPaperVo> showRecordPaper(@RequestParam("id") Long id) {
        CommonResponse<ExamRecordPaperVo> commonResponse = examRecordService.showRecordPaper(id);
        return commonResponse;
    }

    /**
     * 查询我的这个任务的正在进行中的考试记录id
     */
    @SatPermission(apiDesc = "查询我的这个任务的正在进行中的考试记录id", satellite = false)
    @PostMapping("/getIngExamRecordId")
    public CommonResponse<Long> getIngExamRecordId(@RequestParam("examTaskId") Long examTaskId) {
        BExamRecord examRecord = examRecordService.lambdaQuery().eq(BExamRecord::getExamTaskId, examTaskId).eq(BExamRecord::getUserId, SpaceFusionStpUtil.getLoginId()).eq(BExamRecord::getStatus, ExamRecordStatusEnum.ING).one();
        if (examRecord == null) {
            return CommonResponse.error("没有正在进行中的考试！！！");
        }
        return CommonResponse.success(examRecord.getId());
    }

    /**
     * 提交试卷
     */
    @SatPermission(apiDesc = "提交试卷", satellite = false)
    @PostMapping("/submitPaper")
    public CommonResponse<?> submitPaper(@RequestParam("id") Long id) {
        return examRecordService.submitPaper(id);
    }

}
