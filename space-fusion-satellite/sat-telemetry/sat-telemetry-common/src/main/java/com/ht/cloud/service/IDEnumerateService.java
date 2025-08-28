package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.DEnumerate;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2021-06-08
 */
public interface IDEnumerateService extends IService<DEnumerate> {
    DEnumerate getByLabel(String label);
}
