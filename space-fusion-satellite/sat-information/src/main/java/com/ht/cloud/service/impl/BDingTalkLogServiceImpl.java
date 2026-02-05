package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.dao.mapper.SDingTalkLogMapper;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.entity.SDingTalkLog;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.service.ISDingTalkLogService;
import com.ht.cloud.utils.RobotHelperUtil;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    private IRedisService redisService;

    @Override
    public SDingTalkLog saveData(DingTalkMessage msg) {
        if(  redisService.hHasKey(SatRedisGlobalConstant.HASH_SMC_INFORMATION_DING_MSG_LOCK,msg.getMessageId().toString())){
            //避免重复入库
            return null;
        }
        String content = RobotHelperUtil.getDingMsg(msg);
        SDingTalkLog dingTalkLog = new SDingTalkLog();
        dingTalkLog.setType(msg.getType());
        dingTalkLog.setTitle(msg.getTitle());
        dingTalkLog.setId(msg.getMessageId());
        dingTalkLog.setContent(content);
        dingTalkLog.setSatelliteId(msg.getSatelliteId());
        dingTalkLog.setRefInfo(msg.getRefInfo());
        dingTalkLog.setIsSendSuccess(false);
        LocalDateTime now = LocalDateTime.now();
        now = DateUtil.parseLocalDateTime(DateUtil.formatLocalDateTime(now));
        dingTalkLog.setInsertTime(now);
        this.save(dingTalkLog);
        return dingTalkLog;
    }

}
