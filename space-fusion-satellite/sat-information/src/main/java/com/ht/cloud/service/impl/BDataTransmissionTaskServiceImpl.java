package com.ht.cloud.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatInfoGlobalConstant;
import com.ht.cloud.dao.mapper.BDataTransmissionTaskMapper;
import com.ht.cloud.model.bo.DataTransmissionMessageBO;
import com.ht.cloud.model.bo.TelemetryReceiveBO;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.vo.NettyMessage;
import com.ht.cloud.service.IBDataTransmissionTaskService;
import com.ht.cloud.thread.DataTransMonitorThread;
import com.ht.cloud.utils.ServiceUtil;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2021-11-12
 */
@Slf4j
@Service
public class BDataTransmissionTaskServiceImpl extends ServiceImpl<BDataTransmissionTaskMapper, BDataTransmissionTask> implements IBDataTransmissionTaskService {

    @Override
    public void receiveStart(TelemetryReceiveBO receiveInfo, BStation receiveStation, NettyMessage msg) {
        BSatellite satellite = msg.getSatellite();
        LocalDateTime now = DateUtil.nowWithoutMillisecond();
        /* 找到本圈次 */
        List<BDataTransmissionTask> plans = lambdaQuery()
                .eq(BDataTransmissionTask::getSatelliteId, satellite.getId())
                .between(BDataTransmissionTask::getScheduledStartTime, now.minusMinutes(30), now.plusMinutes(30))
                .isNull(BDataTransmissionTask::getActualEndTime)
                .orderByAsc(BDataTransmissionTask::getScheduledStartTime).list();
        BDataTransmissionTask currDataTask = null;
        if (plans.size() == 0) {
            currDataTask = new BDataTransmissionTask();
            // 该圈次不是计划中圈次
            currDataTask.setScheduledStartTime(now);
            currDataTask.setScheduledEndTime(now.plusMinutes(30));
            currDataTask.setScheduledDuration(30 * 60);
            currDataTask.setMaxElevation(0.0F);
            currDataTask.setMinElevation(0.0F);
            currDataTask.setDescription("实时数传接收自动创建的圈次");
            currDataTask.setCode(String.format("%s_%s", satellite.getEnName(), LocalDateTimeUtil.format(now, "yyyyMMddHHmm")));
            currDataTask.setSatelliteId(satellite.getId());
            currDataTask.setActualStartTime(now);
            currDataTask.setCreateTime(now);
            currDataTask.setUpdateTime(now);
            currDataTask.setDatFileParseFlag(0);
            currDataTask.setInstructionSendFlag(0);
            if (null != receiveStation) {
                currDataTask.setStationId(receiveStation.getId());
            }
            save(currDataTask);
            log.info("{} ,{}该数传圈次不是计划中圈次，已自动添加", satellite.getCnName(), currDataTask.getId());
        } else {
            currDataTask = plans.get(0);
            // 该圈次是计划中圈次，记录遥测开始时间
            lambdaUpdate().eq(BDataTransmissionTask::getId, currDataTask.getId())
                    .set(ObjectUtil.isEmpty(currDataTask.getActualStartTime()), BDataTransmissionTask::getActualStartTime, now)
                    .set(BDataTransmissionTask::getActualEndTime, null).set(BDataTransmissionTask::getUpdateTime, now).update();
            log.info("{} ,{}是计划中数传圈次，记录数传开始接收时间", satellite.getCnName(), currDataTask.getId());
        }
        currDataTask.setActualStartTime(now);
        receiveInfo.setCurrDataTask(currDataTask);
        /* 唤起定时检测线程 */
        VirtualThreadExecutorSingleton.getInstance().execute(new DataTransMonitorThread(satellite.getId(), currDataTask.getId()));
    }

    @Override
    public void receiveEnd(TelemetryReceiveBO receiveInfo, BStation receiveStation) {
        BSatellite satellite = receiveInfo.getSatellite();
        BDataTransmissionTask currentTask = receiveInfo.getCurrDataTask();
        LocalDateTime now = LocalDateTime.now().minusMinutes(SatInfoGlobalConstant.TELEMETRY_EXIT_SEC_TIME);
        Long taskDataId = currentTask.getId();
        long actualDuration = Duration.between(currentTask.getActualStartTime(), now).toMillis() / 1000;
        lambdaUpdate()
                .set(BDataTransmissionTask::getActualEndTime, now)
                .set(BDataTransmissionTask::getScheduledEndTime, now)
                .set(BDataTransmissionTask::getActualDuration, actualDuration)
                .set(BDataTransmissionTask::getScheduledDuration, actualDuration)
                .set(BDataTransmissionTask::getUpdateTime, now)
                .eq(BDataTransmissionTask::getId, taskDataId).update();
        try {
            // 通知数传任务，实时数传结束
            log.info("卫星ID {},数传圈次指令Id  {},通知数传任务，实时数传结束", satellite.getCnName(), taskDataId);
            String redisKey = String.format(SatRedisGlobalConstant.LIST_SMC_INFORMATION_TRANS_DATA, taskDataId);
            ServiceUtil.instance.getRedisService().lPush(redisKey, JacksonUtil.toJsonString(DataTransmissionMessageBO.makeEndNotification(taskDataId)));
        } catch (Exception e) {
            log.error("validateChangeSecretKey", e);
        }
    }
}
