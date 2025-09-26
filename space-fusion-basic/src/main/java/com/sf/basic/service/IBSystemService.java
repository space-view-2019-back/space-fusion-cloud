package com.sf.basic.service;

import com.sf.basic.model.entity.BSystem;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.vo.system.SystemVo;
import com.sf.core.model.vo.system.SystemApiVo;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2025-02-20
 */
public interface IBSystemService extends IService<BSystem> {

    List<SystemVo> assignList(Set<Long> systems,boolean pubFlag);

    List<BSystem> queryAll();

    List<SystemVo> adminList(Set<String> adminSystemSet);
}
