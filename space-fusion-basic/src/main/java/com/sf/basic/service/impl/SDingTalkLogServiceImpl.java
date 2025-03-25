package com.sf.basic.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.basic.dao.mapper.SDingTalkLogMapper;
import com.sf.basic.model.entity.SDingTalkLog;
import com.sf.basic.service.ISDingTalkLogService;
import com.sf.core.model.enums.DingTalkLogEnum;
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
public class SDingTalkLogServiceImpl extends ServiceImpl<SDingTalkLogMapper, SDingTalkLog> implements ISDingTalkLogService {

    @Override
    public void save(DingTalkLogEnum dingTalkLogEnum, String title, String content
            , String webhook, Long satelliteId, Boolean isSendSuccess) {
        SDingTalkLog dingTalkLog = new SDingTalkLog();
        dingTalkLog.setType(dingTalkLogEnum.getValue());
        dingTalkLog.setTitle(title);
        dingTalkLog.setContent(content);
        dingTalkLog.setWebhook(webhook);
        dingTalkLog.setSatelliteId(satelliteId);
        dingTalkLog.setIsSendSuccess(isSendSuccess);
        dingTalkLog.setInsertTime(LocalDateTime.now());
        this.save(dingTalkLog);
    }
}
