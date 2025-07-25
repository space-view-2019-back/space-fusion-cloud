package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.RStationDetail;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-25
 */
public interface IRStationDetailService extends IService<RStationDetail> {

    boolean needUpdateParent(Long dataId);
}
