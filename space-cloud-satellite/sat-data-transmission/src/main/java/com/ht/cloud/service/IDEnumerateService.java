package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.DEnumerate;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-22
 */
public interface IDEnumerateService extends IService<DEnumerate> {

    String getValue(String labelName);

    void initCacheMap();

    DEnumerate getByCache(String label);

}
