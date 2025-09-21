package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankDTO;
import com.ht.cloud.model.dto.exam.SaveExamQuestionBankSwitchStatusDTO;
import com.ht.cloud.model.entity.BExamQuestionBank;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.exam.ExamQuestionBankPageVo;
import com.sf.core.model.bo.CommonResponse;

/**
 * <p>
 * 考试题库表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface IBExamQuestionBankService extends IService<BExamQuestionBank> {

    /**
     * 保存或更新题库
     * @param saveExamQuestionBankDTO
     * @return
     */
    CommonResponse<?> saveData(SaveExamQuestionBankDTO saveExamQuestionBankDTO);

    /**
     * 逻辑删除题库
     * @param id
     * @return
     */
    CommonResponse<?> deleteData(Long id);

    /**
     * 启用禁用题库
     * @param dto
     * @return
     */
    CommonResponse<?> switchStatus(SaveExamQuestionBankSwitchStatusDTO dto);

    CommonResponse<Page<ExamQuestionBankPageVo>> listPage(QueryExamQuestionBankDTO dto);
}
