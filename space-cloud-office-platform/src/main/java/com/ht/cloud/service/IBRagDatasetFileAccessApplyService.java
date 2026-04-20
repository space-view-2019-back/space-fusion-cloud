package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.RagFileAccessApplyStatusEnum;
import com.ht.cloud.model.dto.rag.QueryBRagDatasetFileAccessApplyDTO;
import com.ht.cloud.model.dto.rag.RagDatasetFileAccessApplyDTO;
import com.ht.cloud.model.dto.rag.remoteProcess.RagFileProcessCallbackDTO;
import com.ht.cloud.model.entity.BRagDatasetFileAccessApply;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.vo.rag.BRagDatasetFileAccessApplyVo;
import com.sf.core.model.bo.CommonResponse;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 知识库文件可访问性审批记录表 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-04-09
 */
public interface IBRagDatasetFileAccessApplyService extends IService<BRagDatasetFileAccessApply> {

    CommonResponse<?> startProcess(RagDatasetFileAccessApplyDTO dto);

    CommonResponse<?> applyCallBack(RagFileProcessCallbackDTO dto, RagFileAccessApplyStatusEnum ragFileAccessApplyStatusEnum);

    /**
     * 分页查询列表
     */
    Page<BRagDatasetFileAccessApplyVo> getListPage(QueryBRagDatasetFileAccessApplyDTO query);

    /**
     * 校验用户是否有指定文件的下载审批权限
     *
     * @param userId        用户ID
     * @param fileId        内部文件ID
     * @param checkTime     校验时间点（null则使用当前时间）
     * @return 是否有权限
     */
    boolean checkDownloadAccess(Long userId, Long fileId, LocalDateTime checkTime);

    /**
     * 校验并扣减用户指定文件的下载次数
     *
     * @param userId 用户ID
     * @param fileId 内部文件ID
     * @return 是否成功扣减（true表示有权限且次数扣减成功）
     */
    boolean checkAndDecrementDownloadCount(Long userId, Long fileId, Long accessApplyId);

    /**
     * 根据用户ID获取该用户所属部门对应的允许审批人用户ID列表
     *
     * @param userId 用户ID
     * @return 允许审批人用户ID列表（去重后）
     */
    List<Long> getAllowedApprovalUserIds(Long userId);
}
