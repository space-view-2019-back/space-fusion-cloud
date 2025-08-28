package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BPackageData;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2023-12-08
 */
public interface IBPackageDataService extends IService<BPackageData> {

    void batchInsert(List<BPackageData> dataList);
}
