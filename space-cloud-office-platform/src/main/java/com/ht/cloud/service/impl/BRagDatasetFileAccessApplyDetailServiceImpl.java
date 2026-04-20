package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApplyDetail;
import com.ht.cloud.dao.mapper.BRagDatasetFileAccessApplyDetailMapper;
import com.ht.cloud.service.IBRagDatasetFileAccessApplyDetailService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-04-09
 */
@Slf4j
@Service
public class BRagDatasetFileAccessApplyDetailServiceImpl extends ServiceImpl<BRagDatasetFileAccessApplyDetailMapper, BRagDatasetFileAccessApplyDetail> implements IBRagDatasetFileAccessApplyDetailService {

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean decrementRemainingAttempts(Long accessApplyId, Long fileId) {
        // 使用单条 SQL 原子操作：只有 remaining_attempts > 0 时才扣减
        // 这避免了并发问题和先查询后更新的竞态条件
        UpdateWrapper<BRagDatasetFileAccessApplyDetail> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("access_apply_id", accessApplyId)
                .eq("file_id", fileId)
                .gt("remaining_attempts", 0)  // 关键：只有次数 > 0 才能更新
                .setSql("remaining_attempts = remaining_attempts - 1")
                .setSql("access_count = access_count + 1");

        boolean updated = update(updateWrapper);

        if (!updated) {
            log.warn("扣减失败，可能次数不足或记录不存在, accessApplyId={}, fileId={}",
                    accessApplyId, fileId);
        }

        return updated;
    }
}
