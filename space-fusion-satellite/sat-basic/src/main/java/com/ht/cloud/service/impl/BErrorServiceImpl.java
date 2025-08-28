package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BErrorMapper;
import com.ht.cloud.model.entity.BError;
import com.ht.cloud.service.IBErrorService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-08-26
 */
@Service
public class BErrorServiceImpl extends ServiceImpl<BErrorMapper, BError> implements IBErrorService {

}
