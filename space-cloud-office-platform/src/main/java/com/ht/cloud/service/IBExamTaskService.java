package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.ExamSendMsgToUserDTO;
import com.ht.cloud.model.dto.exam.ExamStartDTO;
import com.ht.cloud.model.dto.exam.QueryExamTaskAnalysisDTO;
import com.ht.cloud.model.dto.exam.QueryExamTaskDTO;
import com.ht.cloud.model.dto.exam.QueryExamTaskShowDTO;
import com.ht.cloud.model.dto.exam.QueryExamUserDTO;
import com.ht.cloud.model.dto.exam.SaveExamTaskDTO;
import com.ht.cloud.model.dto.exam.SaveExamTaskSwitchStatusDTO;
import com.ht.cloud.model.dto.exam.SaveExamTaskUpdateIngDTO;
import com.ht.cloud.model.entity.BExamTask;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.exam.ExamDetailShowAfterSubmitVo;
import com.ht.cloud.model.vo.exam.ExamDetailShowVo;
import com.ht.cloud.model.vo.exam.ExamDetailVo;
import com.ht.cloud.model.vo.exam.ExamTaskAnalysisPageVo;
import com.ht.cloud.model.vo.exam.ExamTaskPageVo;
import com.ht.cloud.model.vo.exam.ExamTaskShowPageVo;
import com.ht.cloud.model.vo.exam.ExamTaskStartVo;
import com.ht.cloud.model.vo.exam.ExamUserPageVo;
import com.sf.core.model.bo.CommonResponse;

import java.util.List;

/**
 * <p>
 * 考试任务表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface IBExamTaskService extends IService<BExamTask> {

    CommonResponse<?> saveData(SaveExamTaskDTO dto);

    CommonResponse<?> updateIngData(SaveExamTaskUpdateIngDTO dto);

    CommonResponse<Page<ExamTaskPageVo>> listPage(QueryExamTaskDTO dto);

    CommonResponse<?> deleteData(Long id);

    CommonResponse<?> switchStatus(SaveExamTaskSwitchStatusDTO dto);

    CommonResponse<Page<ExamTaskShowPageVo>> listShowPage(QueryExamTaskShowDTO dto);

    CommonResponse<ExamDetailShowVo> detailShow(Long id);

    CommonResponse<ExamDetailShowAfterSubmitVo> detailShowAfterSubmit(Long recordId);

    CommonResponse<ExamTaskStartVo> startExam(ExamStartDTO dto);

    CommonResponse<?> publish(Long id);

    CommonResponse<Page<ExamUserPageVo>> listAllExamUserPage(QueryExamUserDTO dto);

    CommonResponse<?> reSendMsgToExamUser(ExamSendMsgToUserDTO dto);

    Page<ExamTaskAnalysisPageVo> listAnalysisReportPage(QueryExamTaskAnalysisDTO dto);

    CommonResponse<ExamDetailVo> detail(Long id);

    CommonResponse<?> withdraw(Long id);
}
