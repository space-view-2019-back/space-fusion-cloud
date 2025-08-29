package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.ExamSyncPaperQuestionContentDTO;
import com.ht.cloud.model.dto.exam.QueryExamPaperDTO;
import com.ht.cloud.model.dto.exam.QueryExamPaperQuestionSortDTO;
import com.ht.cloud.model.dto.exam.SaveExamPaperDTO;
import com.ht.cloud.model.dto.exam.SaveExamPaperSwitchStatusDTO;
import com.ht.cloud.model.entity.BExamPaper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.exam.ExamAnalysisVo;
import com.ht.cloud.model.vo.exam.ExamPaperPageVo;
import com.ht.cloud.model.vo.exam.ExamPaperQuestionVo;
import com.ht.cloud.model.vo.exam.ExamPaperShowBankVo;
import com.sf.core.model.bo.CommonResponse;

import java.util.List;

/**
 * <p>
 * 试卷表 (独立实体) 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface IBExamPaperService extends IService<BExamPaper> {

    CommonResponse<List<ExamPaperShowBankVo>> listBankData(List<Long> bankIdList);

    CommonResponse<?> saveData(SaveExamPaperDTO dto);

    CommonResponse<?> switchStatus(SaveExamPaperSwitchStatusDTO dto);

    CommonResponse<?> deleteData(Long id);

    CommonResponse<Page<ExamPaperPageVo>> listPage(QueryExamPaperDTO dto);

    CommonResponse<List<ExamPaperQuestionVo>> listPaperQuestion(QueryExamPaperQuestionSortDTO dto);

    CommonResponse<?> syncPaperQuestionContent(ExamSyncPaperQuestionContentDTO dto);
}
