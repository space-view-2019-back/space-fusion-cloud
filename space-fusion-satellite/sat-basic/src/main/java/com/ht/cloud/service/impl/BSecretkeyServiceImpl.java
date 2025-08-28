package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BSecretkeyMapper;
import com.ht.cloud.model.entity.BSecretkey;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-15
 */
@Service
public class BSecretkeyServiceImpl extends ServiceImpl<BSecretkeyMapper, BSecretkey> implements IService<BSecretkey> {

}
