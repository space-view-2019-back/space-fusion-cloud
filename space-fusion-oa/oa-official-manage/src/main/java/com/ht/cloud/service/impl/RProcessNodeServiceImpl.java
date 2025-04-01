package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.net.URLEncodeUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.ht.cloud.enums.MeetingWarnWayEnum;
import com.ht.cloud.enums.NodeApplyEnum;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.enums.TemplateTypeEnum;
import com.ht.cloud.model.dto.ding.CustomCardDataDTO;
import com.ht.cloud.model.dto.ding.DingPullCardUserDTO;
import com.ht.cloud.model.dto.meeting.MeetingProcessRefInfoDTO;
import com.ht.cloud.model.dto.process.ApplyProcessNodeDTO;
import com.ht.cloud.model.entity.BMeeting;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.model.entity.BProcessTemplate;
import com.ht.cloud.model.entity.DingCardEntity;
import com.ht.cloud.model.entity.RProcessNode;
import com.ht.cloud.dao.mapper.RProcessNodeMapper;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IBProcessService;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.IRProcessNodeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.feign.SpaceFusionBasicFeignService;
import com.ht.cloud.utils.DingDingUtil;
import com.sf.core.constant.SfCoreDictGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.sys.QuerySystemDTO;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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
    private IDCustomDictService customDictService;

    @Autowired
    private DingDingUtil dingDingUtil;

    @Autowired
    private IBMeetingService meetingService;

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
        sendCardMessage(processNode.getProcessId(), process.getCreateBy());
    }

    /**
     * 处理流程节点审批
     *
     * @param applyProcessNodeDTO 节点审批请求参数
     */
    @Override
    public void applyNode(ApplyProcessNodeDTO applyProcessNodeDTO) {
        // 验证操作状态是否合法
        if (!applyProcessNodeDTO.getProcessStatus().isOperate()) {
            throw new InvalidParamException("操作流程参数异常");
        }
        Long loginId = applyProcessNodeDTO.getLoginId();
        RProcessNode processNode = getById(applyProcessNodeDTO.getNodeId());
        // 验证节点状态和处理人权限
        validProcessNode(processNode, loginId);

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

        // 根据审批结果进行相应处理
        switch (applyProcessNodeDTO.getProcessStatus()) {
            case COMPLETED -> {
                // 节点审批通过，检查是否需要流转到下一节点
                nextHandleNode(process, processNode, loginId);
                sendCustomCardMessage(processNode,process);
            }
            case REJECTED -> {
                // 节点被拒绝，终止整个流程并发送通知
                updateBProcessSendCard(process, processNode, loginId);
            }
        }

    }

    private void sendCustomCardMessage(RProcessNode processNode, BProcess process) {
        if(processNode.isSendCard()){
            if(process.getType().equals(TemplateTypeEnum.MEETING)){
                // 发送会议邀请通知
                String dingDingMeetingNotifyId = customDictService.getValue("DingDingMeetingNotifyId");
                MeetingProcessRefInfoDTO meetingProcessRefInfoDTO = JacksonUtil.parseObject(process.getRefInfo(), MeetingProcessRefInfoDTO.class);
                Map<String, String> cardParamMap = meetingProcessRefInfoDTO.getCardParamMap();
                String mettingTitle = cardParamMap.get("meeting_title");
                cardParamMap.put("meeting_title", mettingTitle + "邀请您参加会议，注意协调时间参与");
                List<Long> joinUserIdLongList = JacksonUtil.jsonToList(meetingProcessRefInfoDTO.getMeeting().getMeetingJoinUserIds(), Long.class);
                // 转换成List<String>
                List<String> joinUserIdList = joinUserIdLongList.stream().map(String::valueOf).toList();
                // 异步发送通知
                VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                    dingDingUtil.sendCardMessage(cardParamMap, joinUserIdList, dingDingMeetingNotifyId);
                });

                // 发送给抄送人
                if (StrUtil.isNotBlank(meetingProcessRefInfoDTO.getMeeting().getApplyCopyUserIds())) {
                    List<Long> copyUserIdLongList = JacksonUtil.jsonToList(meetingProcessRefInfoDTO.getMeeting().getApplyCopyUserIds(), Long.class);
                    if(CollectionUtil.isNotEmpty(copyUserIdLongList)){
                        List<String> copyUserIdList = copyUserIdLongList.stream().map(String::valueOf).toList();
                        cardParamMap.put("meeting_title", mettingTitle + "发起了会议【"+ meetingProcessRefInfoDTO.getMeeting().getSubject() +"】并抄送给你，点击查看会议信息");
                        // 异步发送通知
                        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
                            dingDingUtil.sendCardMessage(cardParamMap, copyUserIdList, dingDingMeetingNotifyId);
                        });
                    }
                }
                // 添加日历提醒
                BMeeting meeting = meetingProcessRefInfoDTO.getMeeting();
                List<Integer> warnWayList = JacksonUtil.jsonToList(meeting.getWarnWays(), Integer.class);
                if(CollectionUtil.isNotEmpty(warnWayList)){
                    List<Integer> meetingWarnTimeList = warnWayList.stream().map(warnWay -> {
                        MeetingWarnWayEnum meetingWarnWayEnum = MeetingWarnWayEnum.getEnum(warnWay);
                        Integer min = meetingWarnWayEnum.getValue().intValue();
                        return min;
                    }).collect(Collectors.toList());
                    String addCalendarsEventsId = dingDingUtil.addCalendarsEvents(meetingProcessRefInfoDTO.getHostUserDingUnionId(), meetingProcessRefInfoDTO.getWarnUserDingUnionIdList(), meetingWarnTimeList, meeting.getStartTime(), meeting.getEndTime(), meeting.getSubject() + "会议提醒", meeting.getSubject() + "会议提醒", meetingProcessRefInfoDTO.getMeetingRoomLocation());
                    if(StrUtil.isNotBlank(addCalendarsEventsId)){
                        BMeeting bMeetingOld = meetingService.getById(meeting.getId());
                        bMeetingOld.setWarnDingCalendarId(addCalendarsEventsId);
                        meetingService.updateById(bMeetingOld);
                    }
                }
            }
        }
    }

    /**
     * 处理下一个节点的流转逻辑
     *
     * @param process     当前处理的流程
     * @param processNode 当前处理的流程节点
     * @param loginId     当前操作人ID
     */
    private void nextHandleNode(BProcess process, RProcessNode processNode, Long loginId) {
        // 查询当前节点序列及后续未完成的节点
        List<RProcessNode> processNodeList = lambdaQuery().select(RProcessNode::getId, RProcessNode::getNodeStatus, RProcessNode::getHandleBy, RProcessNode::getApplyType, RProcessNode::getSequence)
                .eq(RProcessNode::getProcessId, processNode.getProcessId())
                .ge(RProcessNode::getSequence, processNode.getSequence())
                .ne(RProcessNode::getNodeStatus, ProcessStatusEnum.COMPLETED)
                .ne(RProcessNode::getId, processNode.getId())
                .list();
        List<RProcessNode> updateProcessNodeList = new ArrayList<>();

        AtomicInteger handleSeqAtomic = new AtomicInteger(0);
        nextHandleNode(process, processNode, loginId, processNodeList, updateProcessNodeList, handleSeqAtomic);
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
                sendCardMessage(processNode.getProcessId(), userIdList);
            }
        }
    }

    private void nextHandleNode(BProcess process, RProcessNode processNode, Long loginId, List<RProcessNode> processNodeList, List<RProcessNode> updateProcessNodeList, AtomicInteger handleSeqAtomic) {
        // 筛选同序列未完成的节点
        List<RProcessNode> curSeqProcessNodeList = validSeqProcessNode(processNodeList, processNode.getSequence());
        // 当前节点已经处理完成，或者是或签
        if (CollectionUtil.isEmpty(curSeqProcessNodeList)
                || NodeApplyEnum.OR_APPLY.equals(processNode.getApplyType())) {
            // 当前序列节点都已完成，处理后续节点
            Set<Integer> seqSet = processNodeList.stream()
                    .map(RProcessNode::getSequence)
                    .filter(sequence -> !sequence.equals(processNode.getSequence()))
                    .collect(Collectors.toSet());
            if (CollectionUtil.isEmpty(seqSet)) {
                // 无后续节点，流程结束
                updateBProcessSendCard(process, processNode, loginId);
                handleSeqAtomic.set(-1);
                return;
            }

            List<Integer> seqList = seqSet.stream().toList().stream().sorted().toList();
            handleSeqAtomic.set(seqList.getFirst());
            AtomicReference<RProcessNode> nodeAtomic = new AtomicReference<>();

            List<RProcessNode> nextSeqProcessNodeList = new ArrayList<>(processNodeList.stream()
                    .filter(item -> item.getSequence().equals(handleSeqAtomic.get())).toList());

            nextSeqProcessNodeList.forEach(item -> {
                if (item.getHandleBy().equals(loginId)
                        && (NodeApplyEnum.OR_APPLY.equals(processNode.getApplyType()) || nextSeqProcessNodeList.size() == 1)) {
                    nodeAtomic.set(item);
                    item.setHandleAt(LocalDateTime.now());
                    item.setNodeStatus(ProcessStatusEnum.COMPLETED);
                } else {
                    item.setNodeStatus(ProcessStatusEnum.IN_PROGRESS);
                }
            });

            if (ObjectUtil.isNotNull(nodeAtomic.get())) {
                processNodeList.removeIf(item -> item.getHandleBy().equals(loginId));
                List<RProcessNode> nexHanldeProcessNodeList = processNodeList.stream()
                        .filter(item -> item.getSequence() >= handleSeqAtomic.get()).toList();
                nextHandleNode(process, processNode, loginId, nexHanldeProcessNodeList, updateProcessNodeList, handleSeqAtomic);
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
    private void validProcessNode(RProcessNode processNode, Long loginId) {
        if (ObjectUtil.isNull(processNode)) {
            throw new InvalidParamException("流程节点异常");
        }
        // 验证处理人权限和节点状态
        if (!processNode.getHandleBy().equals(loginId)
                || processNode.getNodeStatus().unHandle()) {
            log.error("节点处理人{}#{},状态{}", processNode.getHandleBy(), loginId, processNode.getNodeStatus());
            throw new InvalidParamException("流程节点状态异常");
        }
    }

    @Override
    public void sendCardMessage(Long processId, List<Long> userIdList) {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            sendCardMessageIng(processId, userIdList);
        });
    }

    @Override
    public void sendCardMessage(Long processId, Long userId) {
        sendCardMessage(processId, Collections.singletonList(userId));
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
     * @param processId  流程ID
     * @param userIdList 接收用户ID列表
     */
    private void sendCardMessageIng(Long processId, List<Long> userIdList) {
        Map<Long, UserBasicInfoVo> basicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        List<DingPullCardUserDTO> receiverUserIdList = userIdList.stream().map(item -> new DingPullCardUserDTO(basicInfoVoMap.get(item).getDingId())).toList();
        BProcess process = processService.getById(processId);
        BProcessTemplate processTemplate = processTemplateService.getById(process.getTemplateId());
        Map<String, Object> cardParamsMap = generateCardParamMap(basicInfoVoMap, process, processTemplate);

        String callUrl = spaceFusionBasicFeignService.dictGet(SfCoreDictGlobalConstant.OA_WEB_APPLY_CALL_DOMAIN).getInfo();
        receiverUserIdList.forEach(pullCardUserDTO -> {
            DingDingUtil.dingUtil.sendPullCardMessage(cardParamsMap, pullCardUserDTO, callUrl, processTemplate.getCardId());
        });


    }

    /**
     * 生成卡片参数映射
     *
     * @param process         流程信息
     * @param processTemplate 流程模板
     * @return 卡片参数映射
     */
    private Map<String, Object> generateCardParamMap(Map<Long, UserBasicInfoVo> basicInfoVoMap, BProcess process, BProcessTemplate processTemplate) {
        /* 通用参数 */
        Map<String, Object> cardParamsMap = new HashMap<>();
        cardParamsMap.put("outId", process.getId().toString());
        cardParamsMap.put("system", processTemplate.getSystemName());
        cardParamsMap.put("notifyType", processTemplate.getName());
        cardParamsMap.put("status", process.getProcessStatus().getDesc());
        cardParamsMap.put("statusImage", process.getProcessStatus().imageName());
        cardParamsMap.put("reqUrl",
                String.format("dingtalk://dingtalkclient/page/link?pc_slide=true&url=%s",
                        URLEncodeUtil.encode(String.format("%s/%s", spaceFusionBasicFeignService.dictGet(SfCoreDictGlobalConstant.OA_WEB_APPLY_DOMAIN).getInfo()
                                , process.getId()))
                )
        );
        List<CustomCardDataDTO> customCardDataDTOS = JacksonUtil.jsonToList(processTemplate.getCardData(), CustomCardDataDTO.class);
        customCardDataDTOS.addFirst(CustomCardDataDTO.makeDTO("icon_file", "主题", process.getSubject()));
        Map<String, CustomCardDataDTO> customCardDataMaps = customCardDataDTOS.stream().collect(Collectors.toMap(CustomCardDataDTO::getValue, Function.identity()));
        ((DingCardEntity) Objects.requireNonNull(JacksonUtil.parseObject(process.getRefInfo(), processTemplate.getType().getTClass()))).putCardParams(customCardDataMaps);
        /* 尾部 */
        customCardDataDTOS.add(CustomCardDataDTO.makeDTO("icon_signal", "发起人", basicInfoVoMap.get(process.getCreateBy()).getNickname()));
        customCardDataDTOS.add(CustomCardDataDTO.makeDTO("icon_clock", "发起时间", LocalDateTimeUtil.formatNormal(process.getCreateAt())));

        cardParamsMap.put("dataList", customCardDataDTOS);
        return cardParamsMap;
    }

}
