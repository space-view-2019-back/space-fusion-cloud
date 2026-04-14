package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.entity.BRagDatasetFileAccessApply;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.vo.rag.BRagDatasetFileAccessApplyFileVo;

import java.util.List;

/**
 * <p>
 * 知识库文件可访问性审批记录表 Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-04-09
 */
public interface BRagDatasetFileAccessApplyMapper extends BaseMapper<BRagDatasetFileAccessApply> {

    /**
     * 根据审批申请ID查询文件详情列表（包含文件id、文件名、剩余下载次数）
     *
     * @param accessApplyId 审批申请ID
     * @return 文件详情列表
     */
    List<BRagDatasetFileAccessApplyFileVo> selectFileDetailListByApplyId(Long accessApplyId);

    /**
     * 根据审批申请ID列表批量查询文件详情列表
     *
     * @param accessApplyIds 审批申请ID列表
     * @return 文件详情列表
     */
    List<BRagDatasetFileAccessApplyFileVo> selectFileDetailListByApplyIds(List<Long> accessApplyIds);
}
