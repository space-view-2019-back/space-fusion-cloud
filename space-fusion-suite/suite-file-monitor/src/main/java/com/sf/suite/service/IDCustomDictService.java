package com.sf.suite.service;

import com.ht.cloud.model.entity.DCustomDict;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
public interface IDCustomDictService extends IService<DCustomDict> {

    String getValue(String labelName);
}
