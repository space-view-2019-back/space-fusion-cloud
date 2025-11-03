package com.sf.quality.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.quality.dao.mapper.RWaveModelSubsystemMapper;
import com.sf.quality.model.entity.RWaveModelSubsystem;
import com.sf.quality.service.IRWaveModelSubsystemService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 型号分系统关联表，记录型号包含的分系统 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-10-24
 */
@Service
public class RWaveModelSubsystemServiceImpl extends ServiceImpl<RWaveModelSubsystemMapper, RWaveModelSubsystem> implements IRWaveModelSubsystemService {

}
