package com.sf.suite.service;

import com.sf.suite.model.entity.DCustomDict;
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
