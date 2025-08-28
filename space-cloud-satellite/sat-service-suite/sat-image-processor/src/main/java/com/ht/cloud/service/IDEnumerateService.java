package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;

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

}
