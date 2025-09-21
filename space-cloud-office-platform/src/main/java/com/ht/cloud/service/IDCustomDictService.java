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

    String getPromptsValue(String labelName);

    <T> T getObject(String labelName, Class<T> clazz);

    void setValue(String labelName, String value);

    String getName(String labelName);
}
