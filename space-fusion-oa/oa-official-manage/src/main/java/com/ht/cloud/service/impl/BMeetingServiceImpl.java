package com.ht.cloud.service.impl;

import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.dao.mapper.BMeetingMapper;
import com.ht.cloud.service.IBMeetingService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 会议表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-03-25
 */
@Service
public class BMeetingServiceImpl extends ServiceImpl<BMeetingMapper, BMeeting> implements IBMeetingService {

}
