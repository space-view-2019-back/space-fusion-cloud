package com.wfms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.wfms.entity.SUserLoginLog;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2023-01-28
 */
public interface ISUserLoginLogService extends IService<SUserLoginLog> {

    Map<Long, SUserLoginLog> getLastLoginInfo(List<Long> userIds);
}
