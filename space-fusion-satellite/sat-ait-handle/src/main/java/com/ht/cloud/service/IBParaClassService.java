package com.ht.cloud.service;

import com.ht.cloud.cache.AitDynamicDataSourceCache;
import com.ht.cloud.model.entity.BParaClass;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author wh
 * @since 2025-11-10
 */
public interface IBParaClassService extends IService<BParaClass> {

    void initParamClass(AitDynamicDataSourceCache aitDynamicDataSourceCache,String dsKey , List<Long> satelliteNumList);
}
