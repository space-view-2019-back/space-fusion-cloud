package com.sf.biz.service;

import com.sf.biz.model.entity.DCustomDict;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-22
 */
public interface IDCustomDictService extends IService<DCustomDict> {

    String getValue(String labelName);
}
