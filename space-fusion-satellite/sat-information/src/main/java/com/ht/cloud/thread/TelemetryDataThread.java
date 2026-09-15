package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.thread.ThreadUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.constant.SatInfoGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.model.bo.*;
import com.ht.cloud.model.dto.algorithmCalc.OutsideCallBackParamDataDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.*;
import com.ht.cloud.model.vo.NettyMessage;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.utils.*;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.websocket.SendWebSocketMessage;
import com.sf.core.model.bo.websocket.WebSocketMsgTypeEnum;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.HexUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;


@Slf4j
public class TelemetryDataThread extends Thread {

    /**
     * 卫星
     */
    private BSatellite satellite;

    /**
     * 供应商
     */
    private BProvider provider;

    /**
     * TCP 信息
     */
    private BProviderTcp providerTcp;

    @Getter
    private TelemetryReceiveBO receiveInfo;

    private boolean isReceiveTelemetry;
    private Long TELEMETRY_TIME = 60L * SatInfoGlobalConstant.TELEMETRY_EXIT_SEC_TIME;

    /**
     * 接收结束标识（保证结束逻辑只执行一次）
     */
    private final AtomicBoolean ended = new AtomicBoolean(false);


    public TelemetryDataThread(TelemetryReceiveBO receiveInfo) {
        super();
        this.receiveInfo = receiveInfo;
        this.satellite = receiveInfo.getSatellite();
        this.providerTcp = receiveInfo.getProviderTcp();
        this.provider = receiveInfo.getProvider();
        this.isReceiveTelemetry = ProviderTcpTypeEnum.RECEIVE_TELEMETRY.equals(providerTcp.getType());
        ServiceUtil.instance.getTelemetryThreadCache().put(satellite.getId() + "_" + providerTcp.getType(), this);
    }

    private void receiveStart(NettyMessage msg) {
        // 全局数据接收标识：
        ServiceUtil.instance.getRedisService().set(SatRedisGlobalConstant.HASH_SMC_INFORMATION_RECEIVE_TELEMETRY, Boolean.TRUE.toString(), TELEMETRY_TIME);
        // 标识接收信息
        ServiceUtil.instance.getRedisService().set(String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_ING_PRO_ID_SAT_ID, provider.getId(), satellite.getId()), "1");
        // 数据接收标识
        String receiveKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_SATELLITE_RECEIVE_DATA, providerTcp.getId(), satellite.getId(),
                providerTcp.getType());
        ServiceUtil.instance.getRedisService().set(receiveKey, "1", ServiceUtil.instance.getDataReceiveDelay());

        LocalDateTime now = DateUtil.nowWithoutMillisecond();
        // 存放最新地面站标识
        String stationKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_STATION, satellite.getId());
        ServiceUtil.instance.getRedisService().set(stationKey, msg.getSendSrc());
        /* 状态不是开始，需要发送通知 */
        if (!ReceiveStatusEnum.START.equals(receiveInfo.getStatus())) {
            /* 发送遥测参数接收开始消息到钉钉 */
            String title = String.format("%s 接收开始", providerTcp.getType().getDesc());
            String warningMsg = MarkdownUtil.generateBoldContent(title);
            DingTalkMessage dingMsg = new DingTalkMessage(satellite.getId(), satellite.getCnName(), warningMsg, DingTalkLogEnum.EXIT_ENTRY);
            ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(satellite.getId())), dingMsg);
            log.info("{}#{}", provider.getName(), title);
            BStation receiveStation = getReceiveStation();
            VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                try {

                    String content = String.format("%s_%s,入境时间:%s", satellite.getCnName(),title,DateUtil.formatByDefault(now));
                    /* 通知 user模块，遥测开始 */
                    ServiceUtil.instance.getSpaceFusionBasicFeignService().pushSocketMsg( SendWebSocketMessage.makeVo(WebSocketMsgTypeEnum.TELEMETRY_RECEIVE_START,content));

                } catch (Exception e) {
                    log.info(e.getMessage(), e);
                }
            });
            if (isReceiveTelemetry) {
                ServiceUtil.instance.getTelemetryPlanService().receiveStart(receiveInfo, receiveStation, msg);
            } else {
                ServiceUtil.instance.getDataTransmissionTaskService().receiveStart(receiveInfo, receiveStation, msg);
            }
        }
        /* 如果是遥测进行对应的处理 */
        if (isReceiveTelemetry) {
            /* 遥测数据缓存至Redis*/
            pushTelemetryData(msg);

            /*查询当前圈次*/
            String telemetryId = String.valueOf(receiveInfo.getCurrentPlan().getId());
            String tStaKey = String.format(SatRedisGlobalConstant.HASH_SMC_INFORMATION_RECEIVE_STATION, telemetryId);
            Object satInfo = ServiceUtil.instance.getRedisService().hGet(tStaKey, msg.getSendSrc());
            StationInfo info = new StationInfo(msg.getSendSrc(), LocalDateTime.now());
            if (ObjectUtil.isNotEmpty(satInfo)) {
                info = JacksonUtil.parseObject(satInfo.toString(), StationInfo.class);
            }
            info.setEndTime(LocalDateTime.now());
            info.setAlreadyPushMsg(false);
            ServiceUtil.instance.getRedisService().hSet(tStaKey, msg.getSendSrc(), JacksonUtil.toJsonString(info));
            /*异步推送至MQ进行遥测数据解析,默认三秒超时*/
            TelemetryFrameDataMessage tcpData = new TelemetryFrameDataMessage(
                    satellite.getId(), HexUtil.hexToBytes(msg.getTelemetryData()),
                    new TelemetryParseConfig(receiveInfo.getCurrentPlan().getId(),
                            DateUtil.toTimestamp(LocalDateTime.now()), msg.getTypeEnum().getDataType()));
//            log.info("遥测转发 ====>> {}",JacksonUtil.toJsonString(tcpData));
            ServiceUtil.instance.getRocketMQService().syncSendOrderly(SatRocketMQGlobalConstant.TOPIC_TELEMETRY_FRAME_DATA_MSG.concat(satellite.getId().toString()), tcpData);
        } else {
            List<DataTransmissionMessageBO> transDataList = msg.getTransDatas();
            if (CollectionUtil.isNotEmpty(transDataList)) {
                transDataList.forEach(item -> {
                    item.setTaskId(receiveInfo.getCurrDataTask().getId());
                });
                /* 数传数据缓存至Redis*/
                pushTransData(transDataList);
            }
        }
        receiveInfo.setStatus(ReceiveStatusEnum.START);
    }

    private BStation getReceiveStation() {
        if (TcpDataTypeEnum.SOURCE.equals(providerTcp.getDataType())) {
            return null;
        }
        BStation receiveStation = null;
        // 存放最新地面站标识
        String stationKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_STATION, satellite.getId());
        Object stationBitObj = ServiceUtil.instance.getRedisService().get(stationKey);
        /* 直连不需要进行站点判断 */
        if (ObjectUtil.isNotEmpty(stationBitObj)) {
            String stationMark = stationBitObj.toString();
            receiveStation = ServiceUtil.instance.getStationService().lambdaQuery().eq(BStation::getBitMark, stationMark).eq(BStation::getProviderId, provider.getId()).one();
            if (receiveStation == null) {
                String staMsgFmt = " %s【%s】出现未知地面站标识【%s】";
                String staWarningMsg = String.format(staMsgFmt, providerTcp.getName(), satellite.getCnName(), stationMark);
                DingTalkMessage staMsg = new DingTalkMessage(satellite.getId(), providerTcp.getType().getDesc() + " 检测到未知地面站", staWarningMsg, DingTalkLogEnum.STATION_EXCEPTION);
                ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(satellite.getId())), staMsg);
            }
        }
        return receiveStation;
    }

    private void receiveEnd() {
        /* CAS 保证结束逻辑只执行一次（手动触发与自动超时并发安全） */
        if (!ended.compareAndSet(false, true)) {
            return;
        }
        receiveSuspend();
        // 移除标识接收信息
        ServiceUtil.instance.getRedisService().del(String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_ING_PRO_ID_SAT_ID, provider.getId(), satellite.getId()));
        log.info("{}#{} 接收结束！！！！", satellite.getCnName(), providerTcp.getType().getDesc());
        BStation receiveStation = getReceiveStation();

        /* 移除上线状态线程 */
        receiveInfo.setStatus(ReceiveStatusEnum.END);
        ServiceUtil.instance.getTelemetryThreadCache().remove(satellite.getId() + "_" + providerTcp.getType());
        if (isReceiveTelemetry) {
            ServiceUtil.instance.getTelemetryPlanService().receiveEnd(receiveInfo, receiveStation);
        } else {
            ServiceUtil.instance.getDataTransmissionTaskService().receiveEnd(receiveInfo, receiveStation);
        }
    }

    private void receiveSuspend() {
        /* 已暂停/已结束直接跳过（出境消息防重） */
        if (ReceiveStatusEnum.SUSPEND.equals(receiveInfo.getStatus())
                || ReceiveStatusEnum.END.equals(receiveInfo.getStatus())) {
            return;
        }
        log.info("{}@暂停,预计出境:{}", satellite.getCnName(), LocalDateTimeUtil.formatNormal(LocalDateTimeUtil.of(receiveInfo.getUpdateTime()).plusMinutes(SatInfoGlobalConstant.TELEMETRY_EXIT_SEC_TIME)));
        /* 状态不是开始，需要发送通知 */
        if (!ReceiveStatusEnum.SUSPEND.equals(receiveInfo.getStatus())) {
            LocalDateTime now = LocalDateTime.now();
            String title = providerTcp.getType().getDesc() + " 接收结束";
            /* 发送遥测参数接收结束消息到钉钉 */
            String warningMsg = MarkdownUtil.generateBoldContent(title);
            DingTalkMessage msg = new DingTalkMessage(satellite.getId(), satellite.getCnName(), warningMsg,
                    DingTalkLogEnum.EXIT_ENTRY);
            ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(msg.getSatelliteId())), msg);
            log.info("{}#{} 发送消息到钉钉", satellite.getCnName(), title);
            /* 实时数传暂停，不需要做其他操作 */
            if (isReceiveTelemetry) {
                BProviderTcp insTcp = ServiceUtil.instance.getProviderTcpService().getProviderTcp(provider.getId(), satellite.getId(), ProviderTcpTypeEnum.SEND_INSTRUCTION);
                /* 暂停指令发送程序 */
                if (ObjectUtil.isNotEmpty(insTcp)) {
                    ServiceUtil.instance.getTelemetryPlanService().suspendSendInstructions(receiveInfo.getCurrentPlan().getId(), provider.getId(), satellite);
                }
            }
            try {
                String content = String.format("%s_%s,出境时间:%s", satellite.getCnName(),title,DateUtil.formatByDefault(now));
                /* 通知 user模块，遥测开始 */
                ServiceUtil.instance.getSpaceFusionBasicFeignService().pushSocketMsg( SendWebSocketMessage.makeVo(WebSocketMsgTypeEnum.COMMON_MESSAGE,content));
            } catch (Exception e) {
                log.info(e.getMessage(), e);
            }
        }
        receiveInfo.setStatus(ReceiveStatusEnum.SUSPEND);
    }

    /**
     * 手动触发接收结束（圈次出境）
     */
    public void manualReceiveEnd() {
        log.info("{}#{} 手动触发接收结束！！！！", satellite.getCnName(), providerTcp.getType().getDesc());
        receiveEnd();
    }

    @Override
    public void run() {
        int endMillis = 60 * 1000 * SatInfoGlobalConstant.TELEMETRY_EXIT_SEC_TIME, sleep = 10 * 1000;
        long subMillis = 0;
        /* 判断是否出境 */
        while (subMillis < endMillis) {
            /* 线程已失效（被手动结束移除或被新线程替换），退出监控 */
            if (ended.get() || ServiceUtil.instance.getTelemetryThreadCache().get(satellite.getId() + "_" + providerTcp.getType()) != this) {
                log.info("{}#{} 接收线程已失效，退出监控！！！！", satellite.getCnName(), providerTcp.getType().getDesc());
                return;
            }
            subMillis = System.currentTimeMillis() - receiveInfo.getUpdateTime();
            if (subMillis > sleep) {
                receiveSuspend();
            }
            ThreadUtil.safeSleep(sleep);
        }
        receiveEnd();
    }

    public void pushReceiveData(NettyMessage msg) {
        receiveInfo.setUpdateTime(System.currentTimeMillis());
        /* 缓存所有的地面站标识，后面再统一转换 */
        if (!receiveInfo.getStationMap().containsKey(msg.getSendSrc())) {
            receiveInfo.getStationMap().put(msg.getSendSrc(), LocalDateTime.now());
        }
        receiveStart(msg);
    }


    private void pushTelemetryData(NettyMessage msg) {
        String redisKey = String.format(SatRedisGlobalConstant.LIST_SMC_INFORMATION_TELEMETRY_DATA, msg.getSatellite().getCnName(), msg.getSendSrc());
        ServiceUtil.instance.getRedisService().lPush(redisKey, msg.getTelemetryData());
    }

    private void pushTransData(List<DataTransmissionMessageBO> transDataList) {
        transDataList.forEach(transData -> {
            String redisKey = String.format(SatRedisGlobalConstant.LIST_SMC_INFORMATION_TRANS_DATA, transData.getTaskId());
            ServiceUtil.instance.getRedisService().lPush(redisKey, JacksonUtil.toJsonString(transData));
        });
    }
}
