package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.exam.QueryExamPaperDTO;
import com.ht.cloud.model.dto.exam.QueryExamQuestionBankDTO;
import com.ht.cloud.model.entity.BExamPaper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.exam.ExamPaperPageVo;
import com.ht.cloud.model.vo.exam.ExamQuestionBankPageVo;

/**
 * <p>
 * 试卷表 (独立实体) Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface BExamPaperMapper extends BaseMapper<BExamPaper> {
    Page<ExamPaperPageVo> listPage(QueryExamPaperDTO dto);
}
