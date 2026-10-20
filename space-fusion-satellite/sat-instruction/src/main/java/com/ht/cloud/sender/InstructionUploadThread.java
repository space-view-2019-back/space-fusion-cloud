package com.ht.cloud.sender;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.date.TimeInterval;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.constant.*;
import com.ht.cloud.exception.InstructionLockException;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.bo.InstructionQueueMessage;
import com.ht.cloud.model.bo.InstructionTcpSendMessage;
import com.ht.cloud.model.bo.WebSocketMessage;
import com.ht.cloud.model.dto.queue.QueueSendConfig;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.*;
import com.ht.cloud.model.vo.InstructionMessageDetailVo;
import com.ht.cloud.model.vo.InstructionMessageHeaderVo;
import com.ht.cloud.model.vo.InstructionParamVo;
import com.ht.cloud.model.vo.InstructionQueueVo;
import com.ht.cloud.utils.CommonUtil;
import com.ht.cloud.utils.ServiceUtil;
import com.ht.cloud.utils.StringUtil;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.RegexUtil;
import com.sf.core.utils.ThreadUtil;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-04-25
 **/

@Slf4j
public class InstructionUploadThread extends Thread {

    /**
     * 当前圈次指令的所有规则（这里用于推送前后判的参数）
     */
    private final List<BInstructionRule> currInsRuleList = new ArrayList<>();
    /**
     * 队列信息
     */
    @Getter
    private final InstructionQueueVo messageHeader = new InstructionQueueVo();

    /**
     * 指令队列发送配置
     */
    private QueueSendConfig queueSendConfig;

    private final ConcurrentHashMap<Long, STelemetryPlanInstructionLog> instructionLogMap = new ConcurrentHashMap<>();

    /**
     * 数据体
     */
    private InstructionQueueMessage instructionQueueMessage;
    /**
     * 当前圈次指令
     */
    private RTelemetryPlanInstruction currInstruction;
    /**
     * 待发送的指令List
     */
    private volatile LinkedList<RTelemetryPlanInstruction> sendInstructionList = new LinkedList<>();

    private Integer errorSize = 0;
    private long sendTimeMillis;

    private volatile Boolean skipJudge = false;

    /**
     * 线程控制锁，用于控制线程的暂停和继续
     */
    private final ReentrantLock stateLock = new ReentrantLock();

    /**
     * 线程继续执行的条件
     */
    private final Condition canContinue = stateLock.newCondition();

    /**
     * 星时就绪的条件
     */
    private final Condition satelliteTimeReady = stateLock.newCondition();

    /**
     * 是否已停止的标志
     */
    private volatile boolean stopped = false;


    @Setter
    private volatile boolean blindThread = false;

    /**
     * 星时是否已就绪
     */
    private volatile boolean satelliteTimeAvailable = false;

    private volatile LocalDateTime queueTime;
    private volatile BSatellite satellite;

    public InstructionUploadThread(InstructionQueueMessage instructionQueueMessage) {
        this.queueTime = LocalDateTime.now();
        // 添加内存缓存
        InstructionSendCenter.satIdSendThreadMap.put(instructionQueueMessage.getTelemetryPlanId(), this);
        this.instructionQueueMessage = instructionQueueMessage;
        ServiceUtil.instance.getRedisService().hSet(SatRedisGlobalConstant.HASH_SMC_INSTRUCTION_SEND_QUEUE, instructionQueueMessage.getTelemetryPlanId().toString(), instructionQueueMessage.toJson());
        this.satellite = ServiceUtil.instance.getSatelliteService().lambdaQuery().select(BSatellite::getCnName,BSatellite::getId).eq(BSatellite::getId, instructionQueueMessage.getSatelliteId()).one();
        BTelemetryPlan telemetryPlan = ServiceUtil.instance.getTelemetryPlanService().lambdaQuery().select(BTelemetryPlan::getCode,BTelemetryPlan::getId).eq(BTelemetryPlan::getId, instructionQueueMessage.getTelemetryPlanId()).one();
        setName(String.format("【%s】%s#", satellite.getCnName(), telemetryPlan.getCode(),telemetryPlan.getId()));
        initQueue();
    }

    private void startPushQueue() {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            log.info("{} 开启实时推送》》》》》", getName());
            while (!isStop()) {
                /*推送实时遥测参数*/
                try {
                    pushThreadMessage();
                } catch (Exception e) {
                    log.info(e.getMessage(), e);
                }
            }
            log.info("{} 出境，实时推送关闭《《《《《《", getName());
        });
    }

    @Override
    public void run() {
        if (!blindThread) {
            // 等待星时就绪
            waitForSatelliteTime();
        } else {
            runMonitorThread();
        }
        // 如果已停止，直接返回
        if (stopped) {
            log.info("{} 指令发送线程，已结束！", getName());
            return;
        }

        // 启动消息推送队列
        startPushQueue();

        // 执行主循环
        executeMainLoop();
    }

    private void runMonitorThread() {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            log.info("{} 开启盲发队列监听 》》》》》", getName());
            while (LocalDateTimeUtil.between(queueTime, LocalDateTime.now(), ChronoUnit.MINUTES) < queueSendConfig.getBlindQueueMinute()) {
                log.info("{} <<<<<<<<<<<<<盲发队列监听 >>>>>>>", getName());
                ThreadUtil.sleep(10 * 1000);
            }
            log.info("{} 盲发队列定时关闭《《《《《《", getName());
            stopQueue("盲发队列自动关闭");
            ServiceUtil.instance.getTelemetryPlanService().lambdaUpdate()
                    .set(BTelemetryPlan::getActualEndTime, LocalDateTime.now())
                    .eq(BTelemetryPlan::getId, instructionQueueMessage.getTelemetryPlanId())
                    .update();
        });
    }

    /**
     * 等待星时就绪，使用条件变量替代 while(true) 循环
     */
    private void waitForSatelliteTime() {
        stateLock.lock();
        try {
            while (!satelliteTimeAvailable && !stopped) {
                LocalDateTime satelliteTime = ServiceUtil.getSatelliteTime(
                        instructionQueueMessage.getSatelliteId(),
                        instructionQueueMessage.getTelemetryPlanId(),
                        false
                );
                if (ObjectUtil.isNotEmpty(satelliteTime)) {
                    satelliteTimeAvailable = true;
                    break;
                }
                log.error("{} 等待星时写入..", getName());
                // 使用超时等待，避免无限等待
                try {
                    satelliteTimeReady.await(1, TimeUnit.SECONDS); // 600ms
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.warn("{} 等待星时被中断", getName());
                    stopped = true;
                    break;
                }
            }
        } finally {
            stateLock.unlock();
        }
    }

    /**
     * 执行主循环，使用条件变量控制暂停和继续，替代 while(true) 循环
     */
    private void executeMainLoop() {
        while (!stopped) {
            stateLock.lock();
            try {
                // 如果处于暂停状态，等待继续信号
                while (isPaused() && !stopped) {
                    try {
                        canContinue.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        log.warn("{} 主循环等待被中断", getName());
                        stopped = true;
                        break;
                    }
                }
            } finally {
                stateLock.unlock();
            }

            // 再次检查是否已停止
            if (stopped) {
                log.info("{} 指令发送线程，已结束！", getName());
                break;
            }
            // 执行线程内容
            try {
                this.sendNextInstruction();
            } catch (Exception e) {
                log.info(e.getMessage(), e);
            }
        }
    }

    private void initInstructionList() {
        log.info("{} 初始化上注指令列表", getName());
        /* 获取当前圈次指令 */
        List<RTelemetryPlanInstruction> telemetryPlanInstructionList = ServiceUtil.instance.getTelemetryPlanInstructionService().lambdaQuery()
                .eq(RTelemetryPlanInstruction::getTelemetryPlanId, instructionQueueMessage.getTelemetryPlanId())
                .notIn(RTelemetryPlanInstruction::getSendStatus, List.of(InstructionStatusEnum.REMOVE, InstructionStatusEnum.SKIP_SEND, InstructionStatusEnum.STOP_SEND))
                .orderByAsc(RTelemetryPlanInstruction::getSort).list();
        log.info("{} 指令列表数量 {}", getName(), telemetryPlanInstructionList.size());
        initQueueParam();
        // 首次初始化需要推送
        createInstructionMessageHeaderList(telemetryPlanInstructionList);
        JacksonUtil.toJsonString(messageHeader);
        /* 初始化指令队列 */
        this.sendInstructionList = telemetryPlanInstructionList.stream().filter(item -> InstructionStatusEnum.isSend(item.getSendStatus())).collect(Collectors.toCollection(LinkedList::new));
    }

    public void initQueueParam() {
        log.info("【{}】，初始化所有指令公共判读规则", instructionQueueMessage.getSatelliteId());
        initQueueParam(ServiceUtil.instance.getInstructionRuleService().getCommonEntityByCache(instructionQueueMessage.getSatelliteId()));
        CollectionUtil.sort(messageHeader.getParamData(), Comparator.comparing(InstructionParamVo::getStageDesc).thenComparing(InstructionParamVo::getParaCode));
    }

    public void initQueueParam(List<BInstructionRule> instructionRuleList) {
        instructionRuleList.forEach(rule -> {
            if (null != rule.getParamId()) {
                generateQueueParamVo(rule.getParamId(), rule.getStageType());
            } else {
                List<Long> paramIdList = RegexUtil.getSnowflakeIds(rule.getRuleDesc()).stream().map(Long::valueOf).toList();
                paramIdList.forEach(item -> {
                    generateQueueParamVo(item, rule.getStageType());
                });
            }
        });
    }

    /**
     * 开始初始化队列，让线程准备就绪
     */
    private void initQueue() {
        /*判据类型排序初始化*/
        queueSendConfig = JacksonUtil.parseObject(ServiceUtil.instance.getSatBasicFeignService().customDictGet(SatCustomDictGlobalConstant.INSTRUCTION_QUEUE_SEND_CFG).getInfo()
                , QueueSendConfig.class);
        /* 初始化指令队列 */
        this.initInstructionList();
        log.info("{}指令发送线程 创建！", getName());

    }

    public void pushThreadMessage() {
        List<InstructionParamVo> paramList = messageHeader.getParamData();
        if (CollectionUtil.isNotEmpty(paramList)) {
            paramList.forEach(param -> {
                generateQueueParamVo(param.getParamId(), null);
            });
            pushCurrentQueueMessage();
        }
        ThreadUtil.safeSleep(1000);
    }

    /**
     * 线程暂停
     */
    public void pausedQueue(String desc) {
        stateLock.lock();
        try {
            instructionQueueMessage.setThreadStatus(ThreadStatusEnum.PAUSED);
            // 推送信息，告诉前台，当前队列已经暂停
            notifyInstructionTopic(InstructionQueueStatusEnum.SUSPEND, desc);
        } finally {
            stateLock.unlock();
        }
    }

    /**
     * 线程继续
     */
    public void normalQueue(String desc) {
        stateLock.lock();
        try {
            notifyInstructionTopic(InstructionQueueStatusEnum.NORMAL, desc);
            instructionQueueMessage.setThreadStatus(ThreadStatusEnum.NORMAL);
            // 唤醒等待的线程
            canContinue.signal();
        } finally {
            stateLock.unlock();
        }
    }

    /**
     * 线程中止
     */
    public void stopQueue(String desc) {
        // 移除掉队列
        ServiceUtil.instance.getRedisService().hDel(SatRedisGlobalConstant.HASH_SMC_INSTRUCTION_SEND_QUEUE, instructionQueueMessage.getTelemetryPlanId().toString());
        // 推送信息，告诉前台，当前队列已经中止
        notifyInstructionTopic(InstructionQueueStatusEnum.STOPPED, desc);
        InstructionSendCenter.satIdSendThreadMap.remove(instructionQueueMessage.getTelemetryPlanId());
        setStop();
    }

    private void setStop() {
        stateLock.lock();
        try {
            stopped = true;
            instructionQueueMessage.setThreadStatus(ThreadStatusEnum.STOPPED);
            // 唤醒所有等待的线程，让它们能够退出
            canContinue.signalAll();
            satelliteTimeReady.signalAll();
        } finally {
            stateLock.unlock();
        }
        pushCurrentQueueMessage();
        ServiceUtil.instance.getTelemetryPlanLogService().save(new STelemetryPlanLog(instructionQueueMessage.getTelemetryPlanId(), messageHeader.toJson(), TelemetryLogType.QUEUE));
        // 更新对应的任务的上注状态
        ServiceUtil.instance.getTelemetryPlanInstructionService().updateSendFlag(instructionQueueMessage.getTelemetryPlanId());
//        ServiceUtil.instance.getTelemetryPlanInstructionService().notifyEf(instructionQueueMessage.getTelemetryPlanId());
    }

    private void skipInstruction(String desc) {
        log.info(desc);
        if (null != currInstruction) {
            InstructionMessageHeaderVo curMsgVo = getCurrInstructionVo();
            curMsgVo.setProcessing(false);
            setInstructionStatus(this.currInstruction, InstructionStatusEnum.SKIP_SEND, desc, false);
            sendInstructionList.poll();
        }
        errorSize = 0;
    }

    /**
     * 推送信息，告诉前台，当前队列的状态
     *
     * @param statusEnum 队列状态 {@link InstructionMessageDetailVo}
     * @param statusDesc 状态描述
     */
    private void notifyInstructionTopic(InstructionQueueStatusEnum statusEnum, String statusDesc) {
        log.info("队列状态【{}】，描述 {}", statusEnum.getDesc(), statusDesc);
        // 推送信息，告诉前台，当前队列的状态
        messageHeader.setQueueStatus(statusEnum);
        setQueueStatusDesc(statusDesc);
        pushCurrentQueueMessage();
    }

    public void setQueueStatusDesc(String statusDesc) {
        messageHeader.setQueueStatusDesc(statusDesc);
    }

    /**
     * 线程工作时执行的内容
     */
    private void sendNextInstruction() {
        /* 队列里还有指令未发送 */
        if (ObjectUtils.isEmpty(sendInstructionList)) {
            pausedQueue("指令队列为空");
            return;
        }
        /* 获取当前指令 */
        currInstruction = sendInstructionList.element();
        getCurrInstructionVo().setProcessing(true);
        if (errorSize >= queueSendConfig.getLoopErrorSizeMap().getOrDefault(currInstruction.getInstructionSendType(), 1)) {
            /*超过重试次数，直接跳过当前指令*/
            skipInstruction(String.format("%s:%s", currInstruction.getDescription(), "超过重试次数"));
            errorSize = 0;
            return;
        }
        boolean isSuccess, isManual = InsSendTypeEnum.MANUAL_SEND.equals(currInstruction.getInstructionSendType());
        try {
            if (isManual) {
                isSuccess = manualSendIns();
                pausedQueue("指令盲发完成");
            } else {
                isSuccess = autoSendIns();
            }
        } catch (InstructionLockException e) {
            log.info(e.getMessage(), e);
            getCurrInstructionVo().setProcessing(false);
            return;
        }
        /* 后判校验成功，移除元素并更新状态 */
        if (isSuccess) {
            getCurrInstructionVo().setProcessing(false);
            if (!isManual) {
                setInstructionStatus(InstructionStatusEnum.HANDLE_SUCCESS, "指令上注成功");
            }
            errorSize = 0;
            sendInstructionList.poll();
            return;
        }

        errorSize++;
        // 通知信息交互，断线重连
        ServiceUtil.instance.getInformationFeignService().reconnectServer(instructionQueueMessage);
        ThreadUtil.safeSleep(queueSendConfig.getAfterJudgeSleepInterval());
        sendNextInstruction();
        log.info("发送异常，错误次数{}", errorSize);

    }

    private void updateResendCount() {
        int afterResendCount = currInstruction.getResendCount() + 1;
        ServiceUtil.instance.getTelemetryPlanInstructionService().lambdaUpdate()
                .eq(RTelemetryPlanInstruction::getId, currInstruction.getId())
                .eq(RTelemetryPlanInstruction::getResendCount, currInstruction.getResendCount())
                .set(RTelemetryPlanInstruction::getResendCount, afterResendCount).update();
        currInstruction.setResendCount(afterResendCount);
        getCurrInstructionVo().setResendCount(afterResendCount);
    }

    private InstructionMessageHeaderVo getCurrInstructionVo() {
        if (ObjectUtil.isNull(currInstruction)) {
            log.error("无指令节点，使用首节点");
            return null;
        }
        return messageHeader.getInstructionMap().get(currInstruction.getId());
    }

    public void skipJudge() {
        this.skipJudge = true;
    }

    private boolean autoSendIns() throws InstructionLockException {
        pushInstructionJudgeMessage(Boolean.FALSE);
        setInstructionStatus(InstructionStatusEnum.BEFORE_JUDGE_ING, "前判中..");
        validateRuleList(InstructionStageTypeEnum.COMMON_BEFORE_JUDGE, InstructionStageTypeEnum.BEFORE_JUDGE, 99999);
        // 判断完成，没有异常，更改指令圈次状态，生成指令日志
        setInstructionStatus(InstructionStatusEnum.BEFORE_JUDGE_SUCCESS, "前判完成..");

        // 计算间隔，避免自动发送过快
        long sendInterval = queueSendConfig.getSendInterval() - (System.currentTimeMillis() - sendTimeMillis);
        if (sendInterval > SatSystemGlobalConstant.DEF_PARENT_ID) {
            log.info("避免发生过快，休眠 {} ms", sendInterval);
            ThreadUtil.safeSleep(sendInterval);
        }
        // 通知 信息交互微服务， 尝试发送指令到地面站
        boolean isSuccess = notifyInformationSendInstruction();
        sendTimeMillis = System.currentTimeMillis();
        // 发送至地面站站失败,标记
        if (!isSuccess) {
            return false;
        }
        updateResendCount();
        isSuccess = validateRuleList(InstructionStageTypeEnum.COMMON_AFTER_JUDGE, InstructionStageTypeEnum.AFTER_JUDGE, queueSendConfig.getAfterSendCount());
        if (!isSuccess) {
            setInstructionStatus(InstructionStatusEnum.AFTER_JUDGE_ERROR, "后判失败");
        }

        return isSuccess;
    }

    private boolean manualSendIns() throws InstructionLockException {
        pushInstructionJudgeMessage(Boolean.TRUE);
        // 通知 信息交互微服务， 尝试发送指令到地面站
        boolean isSuccess = notifyInformationSendInstruction();
        updateResendCount();
        return isSuccess;
    }

    private void pushInstructionJudgeMessage(boolean onlyStation) {
        currInsRuleList.clear();
        Map<String, List<InstructionMessageDetailVo>> insJudeLogMap = new HashMap<>(); // 批量放入redis的历史数据
        if (!onlyStation) {
            insJudeLogMap.put(StringUtil.BEFORE_JUDGE, judgeMessageVo(InstructionStageTypeEnum.COMMON_BEFORE_JUDGE, InstructionStageTypeEnum.BEFORE_JUDGE, currInstruction, InsJudgeStatusEnum.WAIT));
            insJudeLogMap.put(StringUtil.AFTER_JUDGE, judgeMessageVo(InstructionStageTypeEnum.COMMON_AFTER_JUDGE, InstructionStageTypeEnum.AFTER_JUDGE, currInstruction, InsJudgeStatusEnum.WAIT));
        } else {
            insJudeLogMap.put(StringUtil.BEFORE_JUDGE, new ArrayList<>());
            insJudeLogMap.put(StringUtil.AFTER_JUDGE, new ArrayList<>());
        }
        insJudeLogMap.put(StringUtil.SEND_STATION, List.of(new InstructionMessageDetailVo(SatSystemGlobalConstant.DEF_PARENT_ID, "指令待发送", InsJudgeStatusEnum.WAIT)));
        getCurrInstructionVo().putJudeLog(insJudeLogMap);
    }

    private void generateQueueParamVo(Long paramId, InstructionStageTypeEnum stageType) {
        BParamData paramData = ServiceUtil.instance.getInstructionValidateService().getParamData(instructionQueueMessage.getTelemetryPlanId(), paramId);
        // 实时遥测速览实体生成
        InstructionParamVo paramVo = messageHeader.getParamMap().get(paramId);
        if (ObjectUtil.isNull(paramVo)) {
            BParam bParam = ServiceUtil.instance.getInstructionValidateService().getParamByCache(paramId);
//            int sort = queueSendConfig.getStageTypeSortMap().get(stageType);
            String stageDesc = String.format("%s|%s", stageType.getDescription().charAt(0), stageType.getDescription().charAt(2));
            paramVo = new InstructionParamVo(bParam.getParaCode(), bParam.getParaName(), bParam.getId(), stageDesc);
            messageHeader.addParamVo(paramVo);
        }
        paramVo.putValue(paramData);
    }

    public void pushCurrentQueueMessage() {
        // 渲染当前指令的规则参数
//        initQueueParam(currInsRuleList);
        // 推送当前队列信息
        WebSocketMessage webSocketMsg = new WebSocketMessage(WebSocketPushTypeEnum.INSTRUCTION, instructionQueueMessage.getTelemetryPlanId().toString(), messageHeader);
        ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_WEBSOCKET_PUSH_MSG, webSocketMsg);
    }

    private List<InstructionMessageDetailVo> judgeMessageVo(InstructionStageTypeEnum common, InstructionStageTypeEnum other, RTelemetryPlanInstruction telemetryPlanInstruction, InsJudgeStatusEnum judgeStatus) {

        return judgeMessageVo(getInstructionRule(common, other, telemetryPlanInstruction), judgeStatus);
    }

    private List<InstructionMessageDetailVo> judgeMessageVo(List<BInstructionRule> rules, InsJudgeStatusEnum judgeStatus) {

        return rules.stream().map(rule -> {
            currInsRuleList.add(rule);
            // 生成判据VO
            InstructionMessageDetailVo messageDetailVo = new InstructionMessageDetailVo(rule.getId(), judgeStatus);
            switch (rule.getRuleType()) {
                case RuleTypeConstant.DESC_NORMAL, RuleTypeConstant.MODULAR_ADDITION -> {
                    BParam param = ServiceUtil.instance.getInstructionValidateService().getParamByCache(rule.getParamId());
                    String voDesc = param.getParaCode() + StringUtils.SPACE + param.getParaName(), ruleInfo = rule.getRuleDesc().substring(0, 1);
                    if (rule.getRuleType() == RuleTypeConstant.DESC_NORMAL) {
                        voDesc += ("(" + StringUtil.parseProcDesc(param.getProcDesc(), ruleInfo) + ")");
                    } else {
                        voDesc += ("+" + ruleInfo);
                    }
                    messageDetailVo.setDescription(voDesc);
                }
                case RuleTypeConstant.EXPRESSION_CALC ->
                        messageDetailVo.setDescription(ServiceUtil.instance.getInstructionRuleService().transExpCalc(rule.getRuleDesc(), rule.getExpectResult()));
            }
            return messageDetailVo;
        }).collect(Collectors.toList());
    }

    /**
     * 通知信息交互微服务，发送指令
     */
    private boolean notifyInformationSendInstruction() throws InstructionLockException {
        log.info("【{}}】发送指令:{} ", getName(), currInstruction.getDescription());
        InstructionTcpSendMessage tcpSendMessage = InstructionTcpSendMessage.transTcpVo(instructionQueueMessage);
        // 先找到要发往的地面站
        String stationKey = String.format(SatRedisGlobalConstant.STRING_SMC_INFORMATION_RECEIVE_STATION, instructionQueueMessage.getSatelliteId());
        Object stationMark = ServiceUtil.instance.getRedisService().get(stationKey.concat("send"));
        if (ObjectUtil.isNull(stationMark)) {
            log.error("====无地面站发送标识====");
            return false;
        }
        BStation curStation = ServiceUtil.instance.getStationService().lambdaQuery()
                .select(BStation::getBitMark,BStation::getName,BStation::isAos,BStation::getProviderId).eq(BStation::getBitMark, String.valueOf(stationMark))
                .last(SfCoreSystemGlobalConstant.LAST_ONE).one();
        if (ObjectUtil.isNull(curStation)) {
            log.error("!!!异常地面站发送标识【{}】!!!", stationMark);
            return false;
        }
        // 设置供应商
        tcpSendMessage.setProviderId(curStation.getProviderId());
        tcpSendMessage.setStation(curStation);
        log.info("【{}】{}发送指令===>>> {}", curStation.getName(),curStation.getBitMark(), currInstruction.getDescription());
        String sendStationInfo = String.format("指令发往【%s】", curStation.getName());
        pushInstructionData(InsJudgeStatusEnum.WAIT, SatSystemGlobalConstant.DEF_PARENT_ID, sendStationInfo);

        // 指令包装
        String contentBlock = ServiceUtil.instance.getInstructionService().generateInstruction(instructionQueueMessage.getSatelliteId(), currInstruction.getContent(), currInstruction.getInstructionType().getType());
        tcpSendMessage.putInfo(contentBlock, currInstruction);
        log.info("指令包装 {}==>>>>>{}", currInstruction.getContent(), contentBlock);

        int reSendCount = queueSendConfig.getInstructionSendCountMap().getOrDefault(currInstruction.getInstructionSendType(), 1);
        // 获取对地面站发送信息失败的重发次数
        for (int index = 0; index < reSendCount; index++) {
            validateQueueStatus(sendStationInfo + " 异常");
            this.queueTime = LocalDateTime.now();
            try {
                // 发送前记录累加值
                log.info("{} 开始调用信息交互微服务>>>{}", index + 1, JacksonUtil.toJsonString(tcpSendMessage));
                CommonResponse<Object> ret = ServiceUtil.instance.getInformationFeignService().sendInstruction(tcpSendMessage);
                log.info("返回结果为::: {}", JacksonUtil.toJsonString(ret));
                /*成功，更改指令圈次状态，生成指令日志*/
                if (ret.isStatus()) {
                    setInstructionStatus(InstructionStatusEnum.STATION_SUCCESS, sendStationInfo + "成功");
                    pushInstructionData(InsJudgeStatusEnum.SUCCESS, SatSystemGlobalConstant.DEF_PARENT_ID, StrUtil.EMPTY);
                    return true;
                }
                if (skipJudge) {
                    log.info("跳过【{}】", sendStationInfo);
                    return false;
                }
            } catch (Exception e) {
                log.error(e.getMessage(), e);
            }
            // 失败等待在发送
            ThreadUtil.safeSleep(queueSendConfig.getSendTcpSleepInterval());
        }
        setInstructionStatus(InstructionStatusEnum.STATION_ERROR, sendStationInfo + "失败");
        pushInstructionData(InsJudgeStatusEnum.FAIL, SatSystemGlobalConstant.DEF_PARENT_ID, StrUtil.EMPTY);
        DingTalkMessage dingMsg = new DingTalkMessage(instructionQueueMessage.getSatelliteId(), "指令发往" + sendStationInfo + "异常",
                "圈次【" + currInstruction.getId() + "】,指令发往" + sendStationInfo + "出现异常，详情请查看日志", DingTalkLogEnum.SEND_TO_STATION);
        ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingMsg.getSatelliteId())), dingMsg);
        pausedQueue(dingMsg.getContent());
        return false;
    }

    /**
     * @param common      公共判断类型【公共前判，公共后判】
     * @param other       其他判断类型【私有前判，私有后判】
     * @param resendCount 重试次数
     * @return 校验当前指令是否符合规则
     */
    private boolean validateRuleList(InstructionStageTypeEnum common,
                                     InstructionStageTypeEnum other, int resendCount) throws InstructionLockException {
        log.info("{}#{}=>> {}", getName(), common.getDescription(), currInstruction.getDescription());
        /* 指令规则获取 */
        LinkedList<BInstructionRule> ruleList = getInstructionRule(common, other, currInstruction);
        TimeInterval timer = DateUtil.timer();
        boolean isSuccess = this.validateRuleListIng(other, resendCount, ruleList);
        log.info("{}#{}=>> {} 完成！ 耗时# {} ms", getName(), other.getDescription(), currInstruction.getDescription(), timer.interval());
        return isSuccess;
    }

    private void validateQueueStatus(String desc) throws InstructionLockException {
        if (isStop() || isPaused()) {
            String excStr = "【%s】，当前队列状态【%s】";
            throw new InstructionLockException(String.format(excStr, desc, instructionQueueMessage.getThreadStatus().getDescription()));
        }
    }

    /**
     * 校验指令规则列表
     * <p>
     * 该方法用于校验指令规则列表，支持重试机制。对于模加类型的规则，会预先获取参数数据并缓存，
     * 确保使用同一时间段的参数值进行校验。校验过程中会检查队列状态，如果被跳过或超过重试次数则返回失败。
     *
     * @param stageType   判断类型（前判/后判等）
     * @param resendCount 最大重试次数
     * @param rulesList   待校验规则列表（会被修改，校验成功的规则会被移除）
     * @return true-所有规则校验成功，false-校验失败或超过重试次数
     * @throws InstructionLockException 当队列状态异常时抛出
     */
    private Boolean validateRuleListIng(InstructionStageTypeEnum stageType, int resendCount, LinkedList<BInstructionRule> rulesList) throws InstructionLockException {
        // 空规则列表直接返回成功
        if (CollectionUtil.isEmpty(rulesList)) {
            return true;
        }

        // 预处理模加规则：预先获取参数数据并缓存，确保使用同一时间段的参数值
        Map<Long, BParamData> paramDataCache = preprocessModularAdditionRules(rulesList);

        // 执行规则校验循环，支持重试机制
        return validateRulesWithRetry(stageType, resendCount, rulesList, paramDataCache);
    }

    /**
     * 预处理模加规则
     * <p>
     * 对于模加类型的规则，预先获取参数数据并缓存到Map中，同时从规则列表中移除已获取到数据的规则。
     * 如果某个模加规则的参数数据暂时无法获取，则保留在规则列表中等待后续重试。
     *
     * @param rulesList 规则列表（会被修改，已获取到数据的模加规则会被移除）
     * @return 参数数据缓存Map，key为参数ID，value为参数数据
     */
    private Map<Long, BParamData> preprocessModularAdditionRules(LinkedList<BInstructionRule> rulesList) {
        Map<Long, BParamData> paramDataCache = new HashMap<>();
        List<BInstructionRule> modRuleList = new ArrayList<>();
        rulesList.stream().filter(rule -> rule.getRuleType() == RuleTypeConstant.MODULAR_ADDITION)
                .forEach(modRuleList::add);

        int modRuleSize = modRuleList.size();
        if (CollectionUtil.isNotEmpty(modRuleList)) {
            while (paramDataCache.size() != modRuleSize) {
                Iterator<BInstructionRule> modRuleIterator = modRuleList.iterator();
                while (modRuleIterator.hasNext()) {
                    BInstructionRule rule = modRuleIterator.next();
                    BParam param = ServiceUtil.instance.getInstructionValidateService().getParamByCache(rule.getParamId());
                    if (ObjectUtil.isNull(param)) {
                        continue;
                    }
                    BParamData paramData = ServiceUtil.instance.getInstructionValidateService()
                            .getParamData(currInstruction.getTelemetryPlanId(), param);
                    // 如果成功获取到参数数据，则缓存并移除该规则（后续直接使用缓存的数据）
                    if (ObjectUtil.isNotNull(paramData)) {
                        paramDataCache.put(param.getId(), paramData);
                        modRuleIterator.remove();
                    }
                }

            }
        }
        return paramDataCache;
    }

    /**
     * 执行规则校验循环，支持重试机制
     * <p>
     * 循环校验规则列表中的每个规则，校验成功的规则会被移除。如果规则列表不为空，
     * 则等待指定间隔后重试，直到所有规则校验成功或超过最大重试次数。
     *
     * @param stageType      判断类型
     * @param maxRetryCount  最大重试次数
     * @param rulesList      待校验规则列表（会被修改，校验成功的规则会被移除）
     * @param paramDataCache 参数数据缓存Map
     * @return true-所有规则校验成功，false-校验失败或超过重试次数
     * @throws InstructionLockException 当队列状态异常时抛出
     */
    private Boolean validateRulesWithRetry(InstructionStageTypeEnum stageType, int maxRetryCount,
                                           LinkedList<BInstructionRule> rulesList,
                                           Map<Long, BParamData> paramDataCache) throws InstructionLockException {
        int currentRetryCount = 0;

        while (true) {
            // 检查是否被手动跳过
            if (skipJudge) {
                getCurrInstructionVo().setUpdateTime(LocalDateTime.now());
                skipJudge = false;
                return false;
            }
            // 校验当前规则列表中的所有规则
            validateCurrentRules(stageType, rulesList, paramDataCache);
            // 如果所有规则都已校验成功，返回成功
            if (CollectionUtil.isEmpty(rulesList)) {
                return true;
            }
            // 如果还有未校验成功的规则，检查是否超过最大重试次数
            currentRetryCount++;
            if (currentRetryCount > maxRetryCount) {
                log.info("{} 超过最大重试次数 {}", getName(), maxRetryCount);
                return false;
            }
            // 等待指定间隔后重试
            ThreadUtil.safeSleep(queueSendConfig.getJudgeInterval());
            log.info("===={} #{}#=== RetryCount[{}]", getName(), stageType.getDescription(), currentRetryCount);
            getCurrInstructionVo().setUpdateTime(LocalDateTime.now());
        }
    }

    /**
     * 校验当前规则列表中的所有规则
     * <p>
     * 遍历规则列表，对每个规则进行校验。对于模加类型的规则，使用预缓存的参数数据；
     * 对于其他类型的规则，实时获取参数和参数数据。校验成功的规则会被从列表中移除。
     *
     * @param stageType      判断类型
     * @param rulesList      待校验规则列表（会被修改，校验成功的规则会被移除）
     * @param paramDataCache 参数数据缓存Map（用于模加规则）
     * @throws InstructionLockException 当队列状态异常时抛出
     */
    private void validateCurrentRules(InstructionStageTypeEnum stageType, LinkedList<BInstructionRule> rulesList,
                                      Map<Long, BParamData> paramDataCache) throws InstructionLockException {
        Iterator<BInstructionRule> iterator = rulesList.iterator();

        while (iterator.hasNext()) {
            BInstructionRule rule = iterator.next();
            // 校验队列状态，如果队列已停止或暂停则抛出异常
            validateQueueStatus(stageType.getDescription() + "#指令判读异常");

            // 获取规则对应的参数和参数数据
            BParam param = null;
            BParamData paramData = null;


            switch (rule.getRuleType()) {
                case RuleTypeConstant.MODULAR_ADDITION -> {
                    param = ServiceUtil.instance.getParamCache(rule.getParamId());
                    paramData = paramDataCache.get(rule.getParamId());
                }
                case RuleTypeConstant.DESC_NORMAL -> {
                    param = ServiceUtil.instance.getParamCache(rule.getParamId());
                }
            }

            // 校验规则，如果校验成功则从列表中移除
            if (validateInstructionRule(paramData, param, rule)) {
                iterator.remove();
            }
        }
    }

    private boolean validateInstructionRule(BParamData paramData, BParam param, BInstructionRule rule) {
        /* 校验并获取规则描述 */
        boolean isSuccess = ServiceUtil.instance.getInstructionValidateService().validateParamInfo(instructionQueueMessage.getTelemetryPlanId(), paramData, param, rule);
        updateMessageHeaderTime();
        InsJudgeStatusEnum sendStatus = isSuccess ? InsJudgeStatusEnum.SUCCESS : InsJudgeStatusEnum.FAIL;
        pushInstructionData(sendStatus, rule.getId(), StrUtil.EMPTY);
        return isSuccess;
    }


    private void updateMessageHeaderTime() {
        getCurrInstructionVo().setUpdateTime(LocalDateTime.now());
    }

    private void pushInstructionData(InsJudgeStatusEnum judgeStatus, Long dataId, String description) {
        InstructionMessageHeaderVo curInsMsg = getCurrInstructionVo();
        curInsMsg.setUpdateTime(LocalDateTime.now());

        InstructionMessageDetailVo detailVo = curInsMsg.getRuleDetailMap().get(dataId);
        detailVo.setJudgeStatus(judgeStatus);

        if (StrUtil.isNotBlank(description)) {
            detailVo.setDescription(description);
        }
    }

    /**
     * @param common 公共判断类型【公共前判，公共后判】
     * @param other  其他判断类型【私有前判，私有后判】
     * @return 指令校验规则列表
     */
    private LinkedList<BInstructionRule> getInstructionRule(InstructionStageTypeEnum common, InstructionStageTypeEnum other, RTelemetryPlanInstruction telemetryPlanInstruction) {
        LinkedList<BInstructionRule> retRule = new LinkedList<>();
        /* 公共前后判规则获取 */
        /* 若为直接/间接指令，需要去找指令对应的指令判断规则 */
        retRule.addAll(ServiceUtil.instance.getInstructionRuleService().getEntityByCache(common, instructionQueueMessage.getSatelliteId(), null, telemetryPlanInstruction.getInstructionType().getType()));

        if (InstructionTypeEnum.DIRECT_INSTRUCTION.equals(telemetryPlanInstruction.getInstructionType())
                || InstructionTypeEnum.INDIRECT_INSTRUCTION.equals(telemetryPlanInstruction.getInstructionType())) {
            List<BInstructionRule> addRules = ServiceUtil.instance.getInstructionRuleService().getEntityByCache(other,
                    instructionQueueMessage.getSatelliteId(), telemetryPlanInstruction.getInstructionId(), telemetryPlanInstruction.getInstructionType().getType());
            retRule.addAll(addRules);
        }

        return retRule;
    }

    private void setInstructionStatus(InstructionStatusEnum statusEnum, String desc) {
        setInstructionStatus(this.currInstruction, statusEnum, desc, true);
    }

    /**
     * 更新圈次状态，插入指令变更日志
     *
     * @param currInstruction 圈次指令
     * @param statusEnum      状态枚举
     * @param desc            描述
     */
    private void setInstructionStatus(RTelemetryPlanInstruction currInstruction, InstructionStatusEnum statusEnum, String desc, Boolean updateTime) {
        Long instructionId = currInstruction.getId();
        LocalDateTime now = LocalDateTime.now();

        boolean pushQuality = !statusEnum.getQualityType().equals(QualityTypeEnum.TELEMETRY_FRAME_SUCCESS);
        if (pushQuality) {
            // 添加到指令图推送
            CommonUtil.appendQualityInfo(instructionQueueMessage.getTelemetryPlanId(), now, statusEnum.getQualityType());
        }
        LocalDateTime currentSatelliteTime = ServiceUtil.getSatelliteTime(instructionQueueMessage.getSatelliteId(), currInstruction.getTelemetryPlanId(), false);

        /* 获取指令原始状态 */
        STelemetryPlanInstructionLog oldInstruction = instructionLogMap.get(instructionId);
        InstructionStatusEnum oldStatus = InstructionStatusEnum.HANDLE_WAITING;
        String oldStatusDesc = StringUtil.EMPTY;
        if (ObjectUtil.isNotNull(oldInstruction)) {
            oldStatus = oldInstruction.getNewValue();
            oldStatusDesc = oldInstruction.getNewDesc();
        }

        if (!statusEnum.equals(oldStatus)) {
            /* 插入指令变更日志 */
            STelemetryPlanInstructionLog instructionLog = new STelemetryPlanInstructionLog();
            instructionLog.setSatelliteId(satellite.getId());
            instructionLog.setOldValue(oldStatus);
            instructionLog.setOldDesc(oldStatusDesc);
            instructionLog.setNewValue(statusEnum);
            instructionLog.setNewDesc(desc);
            instructionLog.setSatelliteTime(currentSatelliteTime);
            instructionLog.setInsertTime(now);
            instructionLog.setInstructionId(instructionId);
            instructionLog.setTelemetryPlanId(instructionQueueMessage.getTelemetryPlanId());
            ServiceUtil.instance.getInstructionLogService().save(instructionLog);

            instructionLogMap.put(instructionId, instructionLog);
        }

        if (updateTime) {
            currInstruction.setUpdateTime(now);
        }
        currInstruction.setSendStatus(statusEnum);
        if (!messageHeader.getMessageList().isEmpty()) {
            InstructionMessageHeaderVo curInsMsg = getCurrInstructionVo();
            curInsMsg.setUpdateTime(currInstruction.getUpdateTime());
            curInsMsg.setSendStatus(currInstruction.getSendStatus());
        }
        /* 变更指令表中当前指令状态 */
        ServiceUtil.instance.getTelemetryPlanInstructionService().lambdaUpdate()
                .eq(RTelemetryPlanInstruction::getId, instructionId)
                .set(RTelemetryPlanInstruction::getSendStatus, statusEnum)
                .set(RTelemetryPlanInstruction::getUpdateTime, now)
                .set(RTelemetryPlanInstruction::getSendDesc, desc).update();
    }


    /*
     * 移除指定的指令。
     *
     * 该方法根据传入的指令对象，从指令列表、消息头和指令队列中移除相应的指令。
     * 如果指令符合移除条件（指令序号大于等于目标序号减1），则执行移除操作。
     * 移除后会记录操作日志，并调用 normalQueue 方法完成操作。
     *
     * @param instruction 要移除的指令对象
     */
    public void removeInstruction(RTelemetryPlanInstruction instruction) {
        // 从消息头中获取对应指令ID的指令信息
        InstructionMessageHeaderVo removeVo = messageHeader.getInstructionMap().get(instruction.getId());

        // 记录日志，输出删除的指令描述和目标序号
        log.info("删除指令{}，目标序号{}", removeVo.getDescription(), removeVo.getSort());
        sendInstructionList.removeIf(item->item.getId().equals(instruction.getId()));

        sendInstructionList.stream().filter(item->item.getSort() > removeVo.getSort())
                .forEach(item-> item.setSort(item.getSort()-1));
        messageHeader.getMessageList().removeIf(item->item.getId().equals(instruction.getId()));
        resetMessageListIng();
        messageHeader.setQueueStatusDesc("【移除】指令完成");
    }


    /*
     * 获取指令队列中的指定节点（第一个节点或最后一个节点）。
     *
     * 根据传入的插入类型（FIRST_NODE 或 LAST_NODE），从指令队列中返回相应的节点。如果队列为空，返回 null。
     *
     * @param insertType 插入类型，决定返回第一个节点还是最后一个节点
     * @return 返回指令队列中的第一个节点或最后一个节点，如果队列为空或插入类型不匹配则返回 null
     */
    public int getNodeInstructionSort(QueueInsertType insertType, boolean isManual) {
        // 如果指令列表为空，则返回 null
        if (sendInstructionList.isEmpty()) {
            if (ObjectUtil.isNull(currInstruction)) {
                return 0;
            } else {
                return currInstruction.getSort();
            }
        } else {
            // 根据传入的插入类型（FIRST_NODE 或 LAST_NODE）返回队列中的节点
            switch (insertType) {
                case FIRST_NODE:
                    // 如果插入类型是 FIRST_NODE，则返回指令列表中的第一个节点
                    return isManual ? sendInstructionList.getFirst().getSort() - 1 : sendInstructionList.getFirst().getSort();
                case LAST_NODE:
                    // 如果插入类型是 LAST_NODE，则返回指令列表中的最后一个节点
                    return sendInstructionList.getLast().getSort();
                default:
                    // 如果插入类型不匹配，返回 null
                    return 0;
            }
        }
    }

    private void createInstructionMessageHeaderList(List<RTelemetryPlanInstruction> planInstructionList) {
        for (int idx = 0; idx < planInstructionList.size(); idx++) {
            RTelemetryPlanInstruction telemetryPlanInstruction = planInstructionList.get(idx);
            InstructionMessageHeaderVo messageHeaderVo = createInstructionMessageHeader(telemetryPlanInstruction, idx);
            messageHeader.getMessageList().add(messageHeaderVo);
            messageHeader.getInstructionMap().put(telemetryPlanInstruction.getId(), messageHeaderVo);
            Map<String, List<InstructionMessageDetailVo>> insJudeLogMap = messageHeaderVo.getJudgeLog();
            switch (telemetryPlanInstruction.getInstructionSendType()) {
                case AUTO -> {
                    if (InstructionStatusEnum.HANDLE_SUCCESS.equals(telemetryPlanInstruction.getSendStatus())) {
                        // 如果发送成功的的，直接回显状态，其余全部重发
                        insJudeLogMap.put(StringUtil.BEFORE_JUDGE, judgeMessageVo(InstructionStageTypeEnum.COMMON_BEFORE_JUDGE, InstructionStageTypeEnum.BEFORE_JUDGE, telemetryPlanInstruction, InsJudgeStatusEnum.SUCCESS));
                        insJudeLogMap.put(StringUtil.SEND_STATION, List.of(new InstructionMessageDetailVo(SatSystemGlobalConstant.DEF_PARENT_ID, String.format("指令待发送至[%s]", telemetryPlanInstruction.getStationName()), InsJudgeStatusEnum.SUCCESS)));
                        insJudeLogMap.put(StringUtil.AFTER_JUDGE, judgeMessageVo(InstructionStageTypeEnum.COMMON_AFTER_JUDGE, InstructionStageTypeEnum.AFTER_JUDGE, telemetryPlanInstruction, InsJudgeStatusEnum.SUCCESS));
                    }
                }
                case MANUAL_SEND -> {
                    //盲发都是直接出结果的，所以可以直接回写
                    insJudeLogMap.put(StringUtil.SEND_STATION, List.of(new InstructionMessageDetailVo(SatSystemGlobalConstant.DEF_PARENT_ID, String.format("指令待发送至[%s]", telemetryPlanInstruction.getStationName()),
                            InstructionStatusEnum.HANDLE_SUCCESS.equals(telemetryPlanInstruction.getSendStatus()) ? InsJudgeStatusEnum.SUCCESS : InsJudgeStatusEnum.FAIL
                    )));
                    insJudeLogMap.put(StringUtil.BEFORE_JUDGE, new ArrayList<>());
                    insJudeLogMap.put(StringUtil.AFTER_JUDGE, new ArrayList<>());
                }
                default -> log.error("暂不支持的指令回显类型【{}】", telemetryPlanInstruction.getInstructionSendType());

            }
        }
    }


    public static InstructionMessageHeaderVo createInstructionMessageHeader(RTelemetryPlanInstruction telemetryPlanInstruction, int idx) {
        String desc = "Block";
        if (StrUtil.isNotEmpty(telemetryPlanInstruction.getInsCodeType())) {
            desc = telemetryPlanInstruction.getInsCodeType();
        } else if (ObjectUtils.isNotEmpty(telemetryPlanInstruction.getInstructionId())) {
            desc = ServiceUtil.instance.getInstructionMap().get(telemetryPlanInstruction.getInstructionId());
        }
        InstructionMessageHeaderVo insMsg = new InstructionMessageHeaderVo(telemetryPlanInstruction.getId(), String.format("[%s]", desc).concat(telemetryPlanInstruction.getDescription()), telemetryPlanInstruction.getSendStatus());
        insMsg.setInstructionSendType(telemetryPlanInstruction.getInstructionSendType());
        insMsg.setResendCount(telemetryPlanInstruction.getResendCount());
        insMsg.setSort(idx);
        return insMsg;
    }

    /**
     * 自动发送
     */
    public void addInstructionToAutoFirst(List<RTelemetryPlanInstruction> data) {
        addInstructionToFirst(data, 1);
    }

    /**
     * 收到发送
     */
    public void addInstructionToManualFirst(List<RTelemetryPlanInstruction> data) {
        if (ObjectUtil.isNotNull(getCurrInstructionVo())) {
            getCurrInstructionVo().setProcessing(false);
        }
        addInstructionToFirst(data, 0);
    }

    /**
     * 在待发送指令队列最前端添加新指令
     */
    public void addInstructionToFirst(List<RTelemetryPlanInstruction> data, int addOffset) {
        //没有可以发送的指令,或者指令队列为空，直接追加在最后面
        if (CollectionUtil.isEmpty(sendInstructionList)
                || CollectionUtil.isEmpty(messageHeader.getMessageList())) {
            addInstructionToLast(data);
            return;
        }
        this.sendInstructionList.forEach(item -> {
            log.info("当前 sort ==>> {}", item.getSort());
        });
        data.forEach(item -> {
            log.info("插入 sort ==>> {}", item.getSort());
        });
        // 计算出当前的节点位置
        int addSize = data.size();
        for (int idx = addOffset; idx < sendInstructionList.size(); idx++) {
            RTelemetryPlanInstruction telemetryPlanInstruction = sendInstructionList.get(idx);
            telemetryPlanInstruction.setSort(telemetryPlanInstruction.getSort() + addSize);
        }
        this.sendInstructionList.forEach(item -> {
            log.info("当前 sort调整  ==>> {}", item.getSort());
        });
        this.sendInstructionList.addAll(addOffset, data);
        sendInstructionList.sort(Comparator.comparing(RTelemetryPlanInstruction::getSort));
        this.sendInstructionList.forEach(item -> {
            log.info("发送 sort调整 ==>> {}", item.getSort());
        });
        resetMessageList(data);
    }

    public void resetMessageList(List<RTelemetryPlanInstruction> data) {
        createInstructionMessageHeaderList(data);
        resetMessageListIng();
        pushCurrentQueueMessage();
    }

    public void resetMessageListIng() {
        sendInstructionList.forEach(item -> {
            log.info("sort调整 {} ==>> {}", messageHeader.getInstructionMap().get(item.getId()).getSort(), item.getSort());
            messageHeader.getInstructionMap().get(item.getId()).setSort(item.getSort());
        });
        messageHeader.getMessageList().sort(Comparator.comparing(InstructionMessageHeaderVo::getSort));
    }


    /**
     * 在待发送指令队列末尾添加新指令
     */
    public void addInstructionToLast(List<RTelemetryPlanInstruction> data) {
        this.sendInstructionList.addAll(data);
        resetMessageList(data);
    }

    public void setProviderId(Long providerId) {
        if (instructionQueueMessage.getProviderId().equals(providerId)) {
            log.info("供应商切换 {} ===>>>> {}", instructionQueueMessage.getProviderId(), providerId);
            instructionQueueMessage.setProviderId(providerId);
        }
    }

    /**
     * 是否终止
     *
     * @return
     */
    public boolean isStop() {
        return stopped || ThreadStatusEnum.STOPPED.equals(instructionQueueMessage.getThreadStatus());
    }

    /**
     * 是否暂停
     *
     * @return
     */
    public boolean isPaused() {
        return ThreadStatusEnum.PAUSED.equals(instructionQueueMessage.getThreadStatus());
    }

    public boolean isNormal() {
        return ThreadStatusEnum.NORMAL.equals(instructionQueueMessage.getThreadStatus());
    }

    public void printInfo() {
        log.info("指令队列{}，状态【{}】", instructionQueueMessage.getTelemetryPlanId(), instructionQueueMessage.getThreadStatus().getDescription());
    }

}
