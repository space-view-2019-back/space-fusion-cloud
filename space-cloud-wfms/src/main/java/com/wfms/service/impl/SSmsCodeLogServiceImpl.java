/*
package com.wfms.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wfms.dao.mapper.SSmsCodeLogMapper;
import com.wfms.entity.SSmsCodeLog;
import com.wfms.service.ISSmsCodeLogService;
import org.springframework.stereotype.Service;

*/
/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2023-01-28
 *//*

@Service
public class SSmsCodeLogServiceImpl extends ServiceImpl<SSmsCodeLogMapper, SSmsCodeLog> implements ISSmsCodeLogService {
    @Override
    public void saveLog(String mobile, String randomCode, Integer type, Integer exTime) {
        SSmsCodeLog log = new SSmsCodeLog(mobile, randomCode, type);
        log.setExpirationTime(log.getCreateTime().plusMinutes(exTime));
        save(log);
    }
}
*/
