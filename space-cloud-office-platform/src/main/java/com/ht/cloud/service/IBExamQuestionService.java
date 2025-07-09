package com.ht.cloud.service;

import com.ht.cloud.model.dto.exam.SaveExamQuestionDTO;
import com.ht.cloud.model.entity.BExamQuestion;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.CommonResponse;

import java.util.List;

/**
 * <p>
 * 题库题目表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface IBExamQuestionService extends IService<BExamQuestion> {

    CommonResponse<?> saveData(List<SaveExamQuestionDTO> dtoList);

    CommonResponse<?> deleteData(List<Long> idList);

    CommonResponse<List<BExamQuestion>> questionList(Long bankId);
}
