package com.sf.quality.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.quality.dao.mapper.RWaveModelSubsystemDeviceMapper;
import com.sf.quality.model.entity.RWaveModelSubsystemDevice;
import com.sf.quality.service.IRWaveModelSubsystemDeviceService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 型号设备关联表，记录每个型号包含的设备及其状态 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-10-24
 */
@Service
public class RWaveModelSubsystemDeviceServiceImpl extends ServiceImpl<RWaveModelSubsystemDeviceMapper, RWaveModelSubsystemDevice> implements IRWaveModelSubsystemDeviceService {

}
