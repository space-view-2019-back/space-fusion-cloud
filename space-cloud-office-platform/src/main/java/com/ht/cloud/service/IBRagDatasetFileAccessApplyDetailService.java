package com.ht.cloud.service;

import com.ht.cloud.model.entity.BRagDatasetFileAccessApplyDetail;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2026-04-09
 */
public interface IBRagDatasetFileAccessApplyDetailService extends IService<BRagDatasetFileAccessApplyDetail> {

    /**
     * 扣减指定审批明细的剩余下载次数
     *
     * @param accessApplyId 审批申请ID
     * @param fileId        内部文件ID
     * @return 是否成功扣减（true表示次数>0且扣减成功）
     */
    boolean decrementRemainingAttempts(Long accessApplyId, Long fileId);
}
