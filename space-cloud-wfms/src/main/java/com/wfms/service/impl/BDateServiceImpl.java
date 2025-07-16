package com.wfms.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wfms.dao.mapper.BDateMapper;
import com.wfms.entity.BDate;
import com.wfms.service.IBDateService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2023-01-12
 */
@Service
public class BDateServiceImpl extends ServiceImpl<BDateMapper, BDate> implements IBDateService {

}
