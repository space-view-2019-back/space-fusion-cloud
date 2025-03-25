package com.sf.basic.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.dao.mapper.SSmsCodeLogMapper;
import com.sf.basic.model.entity.SSmsCodeLog;
import com.sf.basic.service.ISSmsCodeLogService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wang
 * @since 2023-01-20
 */
@Service
public class SSmsCodeLogServiceImpl extends ServiceImpl<SSmsCodeLogMapper, SSmsCodeLog> implements ISSmsCodeLogService {

    @Override
    public void saveLog(String mobile, String randomCode, Integer type, Integer exTime) {
        SSmsCodeLog log = new SSmsCodeLog(mobile, randomCode, type);
        log.setExpirationTime(log.getCreateTime().plusMinutes(exTime));
        save(log);
    }
}
