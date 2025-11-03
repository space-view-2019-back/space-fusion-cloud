package com.sf.form.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.form.dao.mapper.RWaveModelSubsystemDeviceMapper;
import com.sf.form.model.entity.RWaveModelSubsystemDevice;
import com.sf.form.service.IRWaveModelSubsystemDeviceService;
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
