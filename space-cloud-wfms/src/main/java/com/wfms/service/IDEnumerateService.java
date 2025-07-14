package com.wfms.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.wfms.entity.DEnumerate;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2022-11-07
 */
public interface IDEnumerateService extends IService<DEnumerate> {

    String getValue(String labelName);

}
