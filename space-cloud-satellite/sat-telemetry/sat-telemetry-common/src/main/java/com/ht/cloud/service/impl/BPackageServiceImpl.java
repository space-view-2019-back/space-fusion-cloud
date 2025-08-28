package com.ht.cloud.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BPackageMapper;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.service.IBPackageService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-24
 */
@Service
@DS("pgMaster")
public class BPackageServiceImpl extends ServiceImpl<BPackageMapper, BPackage> implements IBPackageService {

}
