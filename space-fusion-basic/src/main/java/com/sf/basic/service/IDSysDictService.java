package com.sf.basic.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.basic.model.entity.DSysDict;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2025-03-10
 */
public interface IDSysDictService extends IService<DSysDict> {
    String getValue(String labelName);
}
