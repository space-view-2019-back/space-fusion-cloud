package com.sf.quality.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.quality.dao.mapper.RWaveModelUserRoleMapper;
import com.sf.quality.model.entity.RWaveModelUserRole;
import com.sf.quality.service.IRWaveModelUserRoleService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 用户型号角色关联表，记录用户在特定型号下的角色分配 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-10-24
 */
@Service
public class RWaveModelUserRoleServiceImpl extends ServiceImpl<RWaveModelUserRoleMapper, RWaveModelUserRole> implements IRWaveModelUserRoleService {

}
