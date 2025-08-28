package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BTle;

import java.time.LocalDateTime;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2023-02-08
 */
public interface IBTleService extends IService<BTle> {
    /**
     * 获取离给定时间最近的两行数
     *
     * @param satelliteId 卫星id
     * @param time        给定时间
     */
    BTle getLatest(Long satelliteId, LocalDateTime time);
}
