package com.ht.cloud.service;

import com.ht.cloud.model.dto.exam.ExamUserAnswerDTO;
import com.ht.cloud.model.dto.exam.QueryExamAnswerRecordSortDTO;
import com.ht.cloud.model.entity.BExamAnswerRecord;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.CommonResponse;

import java.util.List;

/**
 * <p>
 * 答题记录表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface IBExamAnswerRecordService extends IService<BExamAnswerRecord> {

    CommonResponse<?> answer(ExamUserAnswerDTO userAnswerDTO);

    List<BExamAnswerRecord> listSort(QueryExamAnswerRecordSortDTO dto);
}
