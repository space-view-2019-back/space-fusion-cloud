package com.ht.cloud.service;

import com.ht.cloud.model.entity.BOfficialRelease;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
public interface IBOfficialReleaseService extends IService<BOfficialRelease> {

    List<BOfficialRelease> selectVoList();
}
