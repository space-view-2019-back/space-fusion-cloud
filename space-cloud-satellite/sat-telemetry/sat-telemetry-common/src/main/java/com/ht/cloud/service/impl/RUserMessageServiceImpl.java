package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.RUserMessageMapper;
import com.ht.cloud.model.entity.RUserMessage;
import com.ht.cloud.service.IRUserMessageService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author LJH
 * @since 2021-04-13
 */
@Service
public class RUserMessageServiceImpl extends ServiceImpl<RUserMessageMapper, RUserMessage> implements IRUserMessageService {

}
