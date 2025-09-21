package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.RUserSubscribeGroup;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-08-30
 */
public interface IRUserSubscribeGroupService extends IService<RUserSubscribeGroup> {

    void removeInvalidGroup(Long userId);

}
