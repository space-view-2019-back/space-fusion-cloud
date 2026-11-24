package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.SSatelliteErrorMonitorLogMapper;
import com.ht.cloud.model.entity.SSatelliteErrorMonitorLog;
import com.ht.cloud.service.ISatelliteErrorMonitorLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 卫星异常参数监视记录服务实现类
 * </p>
 *
 * @author wh
 * @since 2026-11-03
 */
@Slf4j
@Service
public class SSatelliteErrorMonitorLogServiceImpl
        extends ServiceImpl<SSatelliteErrorMonitorLogMapper, SSatelliteErrorMonitorLog>
        implements ISatelliteErrorMonitorLogService {

}
