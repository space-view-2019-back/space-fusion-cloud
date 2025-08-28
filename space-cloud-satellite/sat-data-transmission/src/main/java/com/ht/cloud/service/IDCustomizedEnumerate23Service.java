package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.DCustomizedEnumerate23;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-22
 */
public interface IDCustomizedEnumerate23Service extends IService<DCustomizedEnumerate23> {
    String getValue(String labelName);
}
