package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.SDingTalkLogMapper;
import com.ht.cloud.model.entity.SDingTalkLog;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.service.ISDingTalkLogService;
import com.sf.core.utils.DateUtil;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-10-13
 */
@Service
public class BDingTalkLogServiceImpl extends ServiceImpl<SDingTalkLogMapper, SDingTalkLog>
        implements ISDingTalkLogService {

    @Override
    public SDingTalkLog save(DingTalkLogEnum dingTalkLogEnum, String title, String content, String webhook,
                             Long satelliteId, Long robotId, Boolean isSendSuccess) {
        SDingTalkLog dingTalkLog = new SDingTalkLog();
        dingTalkLog.setType(dingTalkLogEnum.getValue());
        dingTalkLog.setTitle(title);
        dingTalkLog.setRobotId(robotId);
        dingTalkLog.setContent(content);
        dingTalkLog.setWebhook(webhook);
        dingTalkLog.setSatelliteId(satelliteId);
        dingTalkLog.setIsSendSuccess(isSendSuccess);
        LocalDateTime now = LocalDateTime.now();
        now = DateUtil.parseLocalDateTime(DateUtil.formatLocalDateTime(now));
        dingTalkLog.setInsertTime(now);
        this.save(dingTalkLog);
        return dingTalkLog;
    }

}
