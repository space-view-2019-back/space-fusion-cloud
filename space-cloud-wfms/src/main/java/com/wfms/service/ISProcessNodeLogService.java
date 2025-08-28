package com.wfms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.wfms.entity.BProcessNode;
import com.wfms.entity.SProcessNodeLog;
import com.wfms.enums.ProcessNodeLogTypeEnum;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2023-01-30
 */
public interface ISProcessNodeLogService extends IService<SProcessNodeLog> {

    SProcessNodeLog saveProcessNodeLog(BProcessNode processNode, Long nowValue, ProcessNodeLogTypeEnum logTypeEnum);

    void batchRemoveLog(List<Long> removeLogsList);
}
