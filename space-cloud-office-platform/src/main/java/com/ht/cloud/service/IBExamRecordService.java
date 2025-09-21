package com.ht.cloud.service;

import com.ht.cloud.model.entity.BExamRecord;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.exam.ExamRecordPaperVo;
import com.sf.core.model.bo.CommonResponse;

/**
 * <p>
 * 考试记录表 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-06-06
 */
public interface IBExamRecordService extends IService<BExamRecord> {

    CommonResponse<ExamRecordPaperVo> showRecordPaper(Long id);

    CommonResponse<?> submitPaper(Long id);

    /**
     * 计算考试分数并更新
     * @param examRecord
     * @return
     */
    CommonResponse<?> calcAndUpdateExamScore(BExamRecord examRecord);
}
