package com.ht.cloud.service;

import com.ht.cloud.model.entity.DCustomDict;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author chenpeihua
 * @since 2025-03-26
 */
public interface IDCustomDictService extends IService<DCustomDict> {
    String getValue(String labelName);

    void setValue(String labelName, String value);
}
