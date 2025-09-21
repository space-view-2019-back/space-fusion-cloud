package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.QueryExamTaskAnalysisDTO;
import com.ht.cloud.model.dto.exam.QueryExamTaskDTO;
import com.ht.cloud.model.dto.exam.QueryExamTaskShowDTO;
import com.ht.cloud.model.entity.BExamTask;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.exam.ExamQuestionBankPageVo;
import com.ht.cloud.model.vo.exam.ExamTaskAnalysisPageVo;
import com.ht.cloud.model.vo.exam.ExamTaskPageVo;
import com.ht.cloud.model.vo.exam.ExamTaskShowPageVo;

/**
 * <p>
 * 考试任务表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface BExamTaskMapper extends BaseMapper<BExamTask> {
    Page<ExamTaskPageVo> listPage(QueryExamTaskDTO dto);

    Page<ExamTaskShowPageVo> listShowPage(QueryExamTaskShowDTO dto);

    Page<ExamTaskAnalysisPageVo> listAnalysisReportPage(QueryExamTaskAnalysisDTO dto);
}
