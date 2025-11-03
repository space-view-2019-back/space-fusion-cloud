package com.sf.form.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.form.dao.mapper.RWaveModelUserRoleMapper;
import com.sf.form.model.entity.RWaveModelUserRole;
import com.sf.form.service.IRWaveModelUserRoleService;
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
