package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.bo.pkg.CustomPackageTime;
import com.ht.cloud.model.entity.BPackage;

import java.util.Map;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-24
 */
public interface IBPackageService extends IService<BPackage> {

    CustomPackageTime getCustomPkgConfig(Long satelliteId, String pkgDesc);

    String callService(String reqUrl, Map<String, String> paramMap);
}
