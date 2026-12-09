package com.ht.cloud.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.net.URLEncodeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.conditions.update.LambdaUpdateChainWrapper;
import com.ht.cloud.enums.*;
import com.ht.cloud.model.dto.ding.DingCardMessageDTO;
import com.ht.cloud.model.dto.meeting.MeetingCalendarUserInfoDTO;
import com.ht.cloud.model.dto.meeting.MeetingRefInfoDTO;
import com.ht.cloud.model.dto.process.ApplyProcessNodeDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.model.entity.DingCardEntity;
import com.ht.cloud.model.entity.RProcessNode;
import com.ht.cloud.dao.mapper.RProcessNodeMapper;
import com.ht.cloud.service.*;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.DingDingUtil;
import com.sf.mq.service.IRocketMQService;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.bo.process.SubmitProcessBO;
import com.sf.core.model.bo.sys.QuerySystemDTO;
import com.sf.core.model.enums.SfNodeApplyEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.CommonUtil;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
@Slf4j
@Service
public class RProcessNodeServiceImpl extends ServiceImpl<RProcessNodeMapper, RProcessNode> implements IRProcessNodeService {

    @Autowired
    private IBProcessService processService;

    @Autowired
    private IBProcessTemplateService processTemplateService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private RProcessNodeMapper processNodeMapper;

    @Autowired
    private IRocketMQService rocketMQService;

    @Autowired
    private DingDingUtil dingDingUtil;

    @Autowired
    private IBMeetingService meetingService;

    @Autowired
    private DynamicServiceCaller dynamicServiceCaller;

    /**
     * 更新流程状态并发送通知卡片
     *
     * @param processNode 当前处理的流程节点
     * @param loginId     当前操作人ID
     */
    private void updateBProcessSendCard(BProcess process, RProcessNode processNode, Long loginId) {
        // 更新主流程状态
        processService.lambdaUpdate().eq(BProcess::getId, processNode.getProcessId())
                .set(BProcess::getProcessStatus, processNode.getNodeStatus())
                .set(BProcess::getUpdateAt, processNode.getHandleAt())
                .set(BProcess::getHandleSequence, 0)
                .set(BProcess::getUpdateBy, loginId)
                .update();

        // TODO: 异步发送卡片给流程发起者
        sendCardMessage(process, process.getCreateBy());
    }

    /**
     * 处理流程节点审批
     *
     * @param applyProcessNodeDTO 节点审批请求参数
     */
    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public void applyNode(ApplyProcessNodeDTO applyProcessNodeDTO) {
        // 验证操作状态是否合法
        if (!applyProcessNodeDTO.getProcessStatus().isOperate()) {
            throw new InvalidParamException("操作流程参数异常");
        }
        Long loginId = applyProcessNodeDTO.getLoginId();
        RProcessNode processNode = getById(applyProcessNodeDTO.getNodeId());
        // 验证节点状态和处理人权限
        String validRet = validProcessNode(applyProcessNodeDTO,processNode, loginId);
        // 检查主流程状态
        BProcess process = processService.getById(processNode.getProcessId());
        if (process.getProcessStatus().unHandle()) {
            throw new InvalidParamException("流程状态异常");
        }

        // 更新节点状态信息
        processNode.setHandleAt(LocalDateTime.now());
        processNode.setDescription(applyProcessNodeDTO.getDescription());
        processNode.setNodeStatus(applyProcessNodeDTO.getProcessStatus());
        updateById(processNode);
        AtomicReference<RProcessNode> lastNode = new AtomicReference<>();
        boolean  isComplete = false;
        // 根据审批结果进行相应处理
        switch (applyProcessNodeDTO.getProcessStatus()) {
            case COMPLETED -> {
                // 节点审批通过，检查是否需要流转到下一节点
                nextHandleNode(lastNode,process, processNode, loginId);
                isComplete = true;
            }
            case REJECTED -> {
                // 节点被拒绝，终止整个流程并发送通知
                process.setProcessStatus(ProcessStatusEnum.REJECTED);
                lastNode.set(processNode);
                updateBProcessSendCard(process, processNode, loginId);
                handleCallBack(process,ProcessStatusEnum.REJECTED);
            }
        }
        if((processNode.isSendCard()  && ObjectUtil.isNull(lastNode.get())) ){
            lastNode.set(processNode);
        }
        if(ObjectUtil.isNotNull(lastNode.get())){
            sendCustomCardMessage(lastNode.get(),process,isComplete);
        }
        if(ProcessStatusEnum.COMPLETED.equals(process.getProcessStatus())){
            handleCallBack(process,ProcessStatusEnum.COMPLETED);
        }
        if(StrUtil.isNotBlank(validRet) && process.getType().equals(TemplateTypeEnum.MEETING)){
            meetingService.lambdaUpdate().eq(BMeeting::getId,process.getRefId())
                    .set(BMeeting::getUnionDebugTime,LocalDateTimeUtil.parse(validRet, DatePattern.NORM_DATETIME_PATTERN)).update();
        }
    }

    private void sendCustomCardMessage(RProcessNode processNode, BProcess process,boolean isComplete) {
        switch (process.getType()){
            case MEETING -> {
                LambdaUpdateChainWrapper<BMeeting> lambdaUpdateChainWrapper = meetingService.lambdaUpdate();
                lambdaUpdateChainWrapper.set(BMeeting::getStatus,isComplete ? MeetingStatusEnum.PROCESS_COMPLETED:MeetingStatusEnum.REJECT) ;
                if(isComplete){
                    MeetingRefInfoDTO meetingRefInfoDTO = JacksonUtil.parseObject(process.getRefInfo(), MeetingRefInfoDTO.class);
                    // 添加日历提醒
                    List<Integer> warnWayList = JacksonUtil.jsonToList(meetingRefInfoDTO.getWarnWays(), Integer.class);
                    if(CollectionUtil.isNotEmpty(warnWayList)){
                        Map<Long, UserBasicInfoVo> basicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
                        List<Integer> meetingWarnTimeList = warnWayList.stream().map(warnWay -> Objects.requireNonNull(MeetingWarnWayEnum.getEnum(warnWay)).getValue().intValue()).collect(Collectors.toList());
                        MeetingCalendarUserInfoDTO meetingCalendarUserInfoDTO = meetingService.makeMeetingCalendarUserInfoDTO(meetingRefInfoDTO, basicInfoVoMap);
                        String addCalendarsEventsId = dingDingUtil.addCalendarsEvents(meetingCalendarUserInfoDTO.getCreateUserIdDingUnionId(), meetingCalendarUserInfoDTO.getMeetingJoinUserIdUnionList(), meetingWarnTimeList, meetingRefInfoDTO.getStartTime(), meetingRefInfoDTO.getEndTime(), meetingRefInfoDTO.getSubject() + "会议提醒", meetingRefInfoDTO.getTopic() + " " + meetingRefInfoDTO.getRemark(), meetingRefInfoDTO.getMeetingRoomName() + "（" +meetingRefInfoDTO.getMeetingRoomLocation() + "）");
                        if(StrUtil.isNotBlank(addCalendarsEventsId)){
                            lambdaUpdateChainWrapper.set(BMeeting::getWarnDingCalendarId,addCalendarsEventsId);
                        } else {
                            throw new InvalidParamException("会议："+ meetingRefInfoDTO.getSubject() + "添加日历失败！");
                        }
                    }
                    // 发送卡片消息
                    meetingService.sendCardMsg(process, meetingRefInfoDTO, MeetingSendCardTypeEnum.INVITE);
                }
                lambdaUpdateChainWrapper.eq(BMeeting::getId,process.getRefId()).update();
            }

        }

    }


    @Override
    public void handleCallBack(BProcess process,ProcessStatusEnum processStatus) {
        // 无需回调的类型（会议、考试、培训等）直接返回，
        // 避免定时任务等非 Web 线程读取 Sa-Token 上下文而抛 SaTokenContextException
        if (!process.getType().needCallback()) {
            return;
        }
        String authorization = StpUtil.getTokenValue();     // 这种回调形式导致不适用定时任务自动审批
        switch (process.getType()) { // 异步和同步调用，二选一
            case RAG_FILE_ACCESS_APPROVE,PRODUCTION_PLANNING -> { // 最保险的做法，三秒后执行回调，需要前端配合3秒内防重复提交和3秒后刷新
                VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                    try {
                        // 延迟 3 秒。虚拟线程 sleep 不会阻塞底层 OS 线程，代价极低
                        Thread.sleep(Duration.ofSeconds(3));

                        // 3秒后执行实际业务逻辑
                        handleCallBackOpt(process, processStatus, authorization);

                    } catch (InterruptedException e) {
                        // 恢复中断状态
                        Thread.currentThread().interrupt();
                    }
                });
                break;
            }
            default -> {    // 不影响原来的业务逻辑
                // 默认处理
                handleCallBackOpt(process, processStatus, authorization);
                break;
            }
        }
    }

    /**
     * 执行回调，调用前须已通过 {@link TemplateTypeEnum#needCallback()} 校验
     */
    private void handleCallBackOpt(BProcess process, ProcessStatusEnum processStatus, String authorization) {
        SubmitProcessBO submitProcessBO = JacksonUtil.parseObject(process.getCallbackInfo(), SubmitProcessBO.class);
        dynamicServiceCaller.callService(submitProcessBO, process.getRefId(), processStatus, authorization);
    }


    /**
     * 处理下一个节点的流转逻辑
     *
     * @param process     当前处理的流程
     * @param processNode 当前处理的流程节点
     * @param loginId     当前操作人ID
     */
    private void nextHandleNode(AtomicReference<RProcessNode> lastNode,BProcess process, RProcessNode processNode, Long loginId) {
        // 查询当前节点序列及后续未完成的节点
        List<RProcessNode> processNodeList = lambdaQuery()
                .eq(RProcessNode::getProcessId, processNode.getProcessId())
                .ge(RProcessNode::getSequence, processNode.getSequence())
                .ne(RProcessNode::getNodeStatus, ProcessStatusEnum.COMPLETED)
                .ne(RProcessNode::getApplyType, SfNodeApplyEnum.CC)
                .ne(RProcessNode::getId, processNode.getId())
                .list();
        List<RProcessNode> updateProcessNodeList = new ArrayList<>();

        AtomicInteger handleSeqAtomic = new AtomicInteger(0);
        nextHandleNode(lastNode,process, processNode, loginId, processNodeList, updateProcessNodeList, handleSeqAtomic);
        if (CollectionUtil.isNotEmpty(updateProcessNodeList)) {
            // 批量更新后续节点状态
            processNodeMapper.batchUpdateNextNodeStatus(updateProcessNodeList);
            // 更新主流程信息
            processService.lambdaUpdate().eq(BProcess::getId, processNode.getProcessId())
                    .set(BProcess::getUpdateAt, processNode.getHandleAt())
                    .set(BProcess::getHandleSequence, handleSeqAtomic.get())
                    .set(BProcess::getUpdateBy, loginId)
                    .update();
            // TODO: 给下一批处理人发送通知卡片
            if(handleSeqAtomic.get() > 0){
                List<Long> userIdList = processNodeList.stream().filter(item -> item.getSequence().equals(handleSeqAtomic.get())).map(RProcessNode::getHandleBy).toList();
                sendCardMessage(process, userIdList,Boolean.FALSE);
            }
        }
    }

    private void nextHandleNode(AtomicReference<RProcessNode> lastNode,BProcess process, RProcessNode processNode, Long loginId, List<RProcessNode> processNodeList, List<RProcessNode> updateProcessNodeList, AtomicInteger handleSeqAtomic) {
        // 筛选同序列未完成的节点
        List<RProcessNode> curSeqProcessNodeList = validSeqProcessNode(processNodeList, processNode.getSequence());
        // 当前节点已经处理完成，或者是或签
        if (CollectionUtil.isEmpty(curSeqProcessNodeList)
                || SfNodeApplyEnum.OR_APPLY.equals(processNode.getApplyType())) {
            // 当前序列节点都已完成，处理后续节点
            Set<Integer> seqSet = processNodeList.stream()
                    .map(RProcessNode::getSequence)
                    .filter(sequence -> !sequence.equals(processNode.getSequence()))
                    .collect(Collectors.toSet());
            if (CollectionUtil.isEmpty(seqSet)) {
                // 无后续节点，流程结束
                process.setProcessStatus(ProcessStatusEnum.COMPLETED);
                updateBProcessSendCard(process, processNode, loginId);
                handleSeqAtomic.set(-1);
                return;
            }

            List<Integer> seqList = seqSet.stream().toList().stream().sorted().toList();
            handleSeqAtomic.set(seqList.getFirst());
            AtomicReference<Integer> nodeAtomic = new AtomicReference<>();
            List<RProcessNode> nextSeqProcessNodeList = new ArrayList<>(processNodeList.stream()
                    .filter(item -> item.getSequence().equals(handleSeqAtomic.get())).toList());
            nextSeqProcessNodeList.forEach(item -> {
                if (item.getHandleBy().equals(loginId)
                        && (SfNodeApplyEnum.OR_APPLY.equals(item.getApplyType()) || nextSeqProcessNodeList.size() == 1)
                        && item.getAutoApply()) {
                    nodeAtomic.set(item.getSequence());
                    lastNode.set(item);
                    item.setHandleAt(LocalDateTime.now());
                    item.setNodeStatus(ProcessStatusEnum.COMPLETED);
                } else {
                    item.setNodeStatus(ProcessStatusEnum.IN_PROGRESS);
                }
            });
            if (ObjectUtil.isNotNull(nodeAtomic.get())) {
                List<RProcessNode> nexHanldeProcessNodeList = processNodeList.stream()
                        .filter(item -> item.getSequence() > handleSeqAtomic.get()).toList();
                nextHandleNode(lastNode,process, processNode, loginId, nexHanldeProcessNodeList, updateProcessNodeList, handleSeqAtomic);
            }
            updateProcessNodeList.addAll(nextSeqProcessNodeList);
        }
    }

    private List<RProcessNode> validSeqProcessNode(List<RProcessNode> processNodeList, Integer sequence) {
        return processNodeList.stream()
                .filter(item -> item.getSequence().equals(sequence)
                        && !item.getNodeStatus().equals(ProcessStatusEnum.COMPLETED))
                .toList();
    }

    /**
     * 验证流程节点状态和处理权限
     *
     * @param processNode 待验证的流程节点
     * @param loginId     当前操作人ID
     */
    private String validProcessNode(ApplyProcessNodeDTO applyProcessNodeDTO, RProcessNode processNode, Long loginId) {
        if (ObjectUtil.isNull(processNode)) {
            throw new InvalidParamException("流程节点异常");
        }
        // 验证处理人权限和节点状态
        if (!processNode.getHandleBy().equals(loginId)
                || processNode.getNodeStatus().unHandle()) {
            log.error("节点处理人{}#{},状态{}", processNode.getHandleBy(), loginId, processNode.getNodeStatus());
            throw new InvalidParamException("流程节点状态异常");
        }
        if (StrUtil.isNotBlank(processNode.getConfirmInfo()) && !processNode.isFirstSeq()) {
            JSONObject jsonObjectCache = JSONObject.parseObject(processNode.getConfirmInfo());
            JSONObject jsonObjectReq = JSONObject.parseObject(applyProcessNodeDTO.getConfirmInfo());
            String inputKey = jsonObjectCache.getString("key"),inputName = jsonObjectCache.getString("name"),inputValue = jsonObjectReq.getString(inputKey);
            if (com.sf.core.utils.StrUtil.isBlank(inputValue)) {
                log.error("自定义流程节点 {} 确认信息异常 {} # REQ {} ",processNode.getNodeName(), processNode.getConfirmInfo(), applyProcessNodeDTO.getConfirmInfo());
                throw new InvalidParamException("自定义流程节点确认信息异常:"+inputName);
            }
            jsonObjectCache.put(inputKey, inputValue);
            processNode.setConfirmInfo(jsonObjectCache.toString());
            String desc = CommonUtil.handleEmpty(applyProcessNodeDTO.getDescription()) + String.format("#【%s : %s】",inputName,inputValue);
            applyProcessNodeDTO.setDescription(desc);
            return inputValue;
        }
        return StrUtil.EMPTY;
    }

    public void sendCardMessage(BProcess process, List<Long> userIdList,boolean updateCard) {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            sendCardMessageIng(process, userIdList,updateCard);
        });
    }

    @Override
    public void sendCardMessage(BProcess process, Long userId) {
        sendCardMessage(process, Collections.singletonList(userId),Boolean.TRUE);
    }

    @Override
    public void sendCardMessage(Long processId, Long userId) {
        sendCardMessage(processService.getById(processId), Collections.singletonList(userId),Boolean.FALSE);
    }

    /**
     * @param systemDTO
     * @return
     */
    @Override
    public Integer handleWaitCount(QuerySystemDTO systemDTO) {
        return processNodeMapper.handleWaitCount(systemDTO);
    }

    /**
     * @param systemDTO
     * @return
     */
    @Override
    public Integer submitCount(QuerySystemDTO systemDTO) {
        return processNodeMapper.submitCount(systemDTO);
    }

    /**
     * @param systemDTO
     * @return
     */
    @Override
    public Integer handleCompleteCount(QuerySystemDTO systemDTO) {
        return processNodeMapper.handleCompleteCount(systemDTO);
    }

    /**
     * @param systemDTO
     * @return
     */
    @Override
    public Integer handleCcCount(QuerySystemDTO systemDTO) {
        return processNodeMapper.handleCcCount(systemDTO);
    }

    /**
     * 发送通知卡片消息
     *
     * @param process  流程
     * @param userIdList 接收用户ID列表
     */
    private void sendCardMessageIng(BProcess process, List<Long> userIdList,boolean updateCard) {
        if (ObjectUtil.isNull(process)) {
            throw  new InvalidParamException("流程不存在");
        }
        if (updateCard) {
            rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,
                    DingCardNotifyBO.makeUpdate(Map.of("status", process.getProcessStatus().getDesc(),"status_image", process.getProcessStatus().imageName()) ,process.getId()));
        }else{
            Map<Long, UserBasicInfoVo> basicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            BProcessTemplate processTemplate = processTemplateService.getById(process.getTemplateId());
            DingCardMessageDTO dingCardMessageDTO = generateCardParamMap(basicInfoVoMap, process, processTemplate);

            rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,
                    DingCardNotifyBO.makeCustom(SystemCodeEnum.OFFICE_PLATFORM,
                            dingCardMessageDTO.getCardParamsMap(),dingCardMessageDTO.getCardJsonParamsMap() ,userIdList
                            ,process.getId(),processTemplate.getCardId()));
        }
    }

    /**
     * 生成卡片参数映射
     *
     * @param process         流程信息
     * @param processTemplate 流程模板
     * @return 卡片参数映射
     */
    private DingCardMessageDTO generateCardParamMap(Map<Long, UserBasicInfoVo> basicInfoVoMap, BProcess process, BProcessTemplate processTemplate) {
        DingCardMessageDTO dingCardMessageDTO = new DingCardMessageDTO();
        /* 通用参数 */
        Map<String, String> cardParamsMap = dingCardMessageDTO.getCardParamsMap();
        cardParamsMap.put("out_id", process.getId().toString());
        cardParamsMap.put("system", processTemplate.getSystemName());
        cardParamsMap.put("notify_type", processTemplate.getName());
        cardParamsMap.put("status", process.getProcessStatus().getDesc());
        cardParamsMap.put("status_image", process.getProcessStatus().imageName());

        List<CustomCardDataDTO> customCardDataDTOS = JacksonUtil.jsonToList(processTemplate.getCardData(), CustomCardDataDTO.class);
        Map<String, CustomCardDataDTO> customCardDataMaps = customCardDataDTOS.stream().collect(Collectors.toMap(CustomCardDataDTO::getValue, Function.identity()));
        customCardDataDTOS.forEach(item->item.setValue(StrUtil.EMPTY));
        switch (process.getType()){
            case PRODUCTION_PLANNING,DIGITAL_BOARD ,BIZ_OPS, RAG_FILE_ACCESS_APPROVE-> {
                //数值转换
                SubmitProcessBO submitProcessBO =   JacksonUtil.parseObject(process.getCallbackInfo(), SubmitProcessBO.class);
                submitProcessBO.getCardInfoMap().forEach((cardKey,cardValue)->{
                    try {
                        customCardDataMaps.get(cardKey).setValue(cardValue);
                    }catch (Exception e){
                        log.error("配置异常 {} ",cardKey);
                    }
                });
            }
            default -> {
                customCardDataDTOS.addFirst(CustomCardDataDTO.makeDTO("icon_file", "主题", process.getSubject()));
                ((DingCardEntity) Objects.requireNonNull(JacksonUtil.parseObject(process.getRefInfo(), processTemplate.getType().getTClass()))).putCardParams(customCardDataMaps);
                customCardDataDTOS.removeIf(item-> StrUtil.isBlank(item.getValue()));
                /* 尾部 */
                customCardDataDTOS.add(CustomCardDataDTO.makeDTO("icon_signal", "发起人", basicInfoVoMap.get(process.getCreateBy()).getNickname()));
                customCardDataDTOS.add(CustomCardDataDTO.makeDTO("icon_clock", "发起时间", LocalDateTimeUtil.formatNormal(process.getCreateAt())));
            }
        }
        customCardDataDTOS.removeIf(item-> StrUtil.isBlank(item.getValue()));
        //记录最后一次卡片信息，分别查找问题
        processService.lambdaUpdate().eq(BProcess::getId,process.getId())
                        .set(BProcess::getCardData,JacksonUtil.toJsonString(customCardDataDTOS)).update();
        dingCardMessageDTO.getCardJsonParamsMap().put("data_list", customCardDataDTOS);
        return dingCardMessageDTO;
    }

}
