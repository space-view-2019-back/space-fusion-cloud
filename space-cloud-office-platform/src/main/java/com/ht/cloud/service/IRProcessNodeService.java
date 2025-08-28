package com.ht.cloud.service;

import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.model.dto.process.ApplyProcessNodeDTO;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.entity.RProcessNode;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.core.model.bo.sys.QuerySystemDTO;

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

    // void sendCardMessage(BProcess process, List<Long> userIdList);

    void handleCallBack(BProcess process, ProcessStatusEnum processStatus);

    void sendCardMessage(BProcess process, Long userId);

    void sendCardMessage(Long processId, Long userId);

    Integer handleWaitCount(QuerySystemDTO systemDTO);

    Integer submitCount(QuerySystemDTO systemDTO);

    Integer handleCompleteCount(QuerySystemDTO systemDTO);

    Integer handleCcCount(QuerySystemDTO systemDTO);

}
