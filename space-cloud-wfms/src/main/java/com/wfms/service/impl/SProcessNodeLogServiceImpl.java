package com.wfms.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.wfms.dao.mapper.SProcessNodeLogMapper;
import com.wfms.entity.BProcessNode;
import com.wfms.entity.SProcessNodeLog;
import com.wfms.enums.ProcessNodeLogTypeEnum;
import com.wfms.service.ISProcessNodeLogService;
import com.wfms.util.QxStpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2023-01-30
 */
@Service
public class SProcessNodeLogServiceImpl extends ServiceImpl<SProcessNodeLogMapper, SProcessNodeLog> implements ISProcessNodeLogService {

    @Autowired
    private SProcessNodeLogMapper processNodeLogMapper;

    @Override
    public SProcessNodeLog saveProcessNodeLog(BProcessNode processNode, Long nowValue, ProcessNodeLogTypeEnum logTypeEnum) {
        SProcessNodeLog processNodeLog = SProcessNodeLog.builder().processId(processNode.getProcessId()).nodeId(processNode.getId())
                .createTime(LocalDateTime.now()).createUserId(SpaceFusionStpUtil.getLoginId())
                .nowValue(nowValue)
                .isDelay(processNode.getIsDelay())
                .logType(logTypeEnum)
                .description(processNode.getDescription())
                .build();
        switch (logTypeEnum) {
            case NODE_STATUS:
                processNodeLog.setBeforeValue(processNode.getNodeStatus().getType().longValue());
                break;
            case ACCESS_STATUS:
                processNodeLog.setBeforeValue(processNode.getAccessStatus().longValue());
                break;
            case APPLY_USER_CHANGE:
                processNodeLog.setBeforeValue(processNode.getApplyUserId());
                break;
            case HANDLE_USER_CHANGE:
                processNodeLog.setBeforeValue(processNode.getHandleUserId());
                break;
        }
        return processNodeLog;
    }


    @Override
    public void batchRemoveLog(List<Long> removeLogsList) {
        processNodeLogMapper.batchRemoveLog(removeLogsList);
    }
}
