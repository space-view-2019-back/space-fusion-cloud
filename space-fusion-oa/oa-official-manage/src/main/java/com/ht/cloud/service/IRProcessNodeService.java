package com.ht.cloud.service;

import com.ht.cloud.model.dto.process.ApplyProcessNodeDTO;
import com.ht.cloud.model.entity.RProcessNode;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.sys.QuerySystemDTO;
import jakarta.validation.Valid;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
public interface IRProcessNodeService extends IService<RProcessNode> {

    void applyNode(ApplyProcessNodeDTO applyProcessNodeDTO);

    void sendCardMessage(Long processId, List<Long> userIdList);

    void sendCardMessage(Long processId, Long userId);

    Integer handleWaitCount(QuerySystemDTO systemDTO);

    Integer submitCount(QuerySystemDTO systemDTO);

    Integer handleCompleteCount(QuerySystemDTO systemDTO);

    Integer handleCcCount(QuerySystemDTO systemDTO);
}
