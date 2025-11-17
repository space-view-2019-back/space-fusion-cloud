package com.sf.form.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.CustomCardDataDTO;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.SfNodeApplyEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.model.vo.system.SystemApiVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.form.dao.mapper.BWaveProcessNodeMapper;
import com.sf.form.model.dto.process.ApplyProcessNodeDTO;
import com.sf.form.model.dto.process.RollbackProcessNodeDTO;
import com.sf.form.model.dto.process.TransferProcessNodeDTO;
import com.sf.form.model.entity.BWaveProcess;
import com.sf.form.model.entity.BWaveProcessNode;
import com.sf.form.model.enums.DingTalkNodeTypeEnum;
import com.sf.form.service.IBWaveProcessNodeService;
import com.sf.form.service.IBWaveProcessService;
import com.sf.form.service.feign.SpaceFusionBasicFeignService;
import com.sf.mq.service.IRocketMQService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 流程节点表 服务实现类
 *
 * @author system
 * @since 2025-01-15
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BWaveProcessNodeServiceImpl extends ServiceImpl<BWaveProcessNodeMapper, BWaveProcessNode> implements IBWaveProcessNodeService {

    @Autowired
    @Lazy
    private IBWaveProcessService waveProcessService;

    @Autowired
    private BWaveProcessNodeMapper waveProcessNodeMapper;

    @Autowired
    private IRocketMQService rocketMQService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Override
    public List<BWaveProcessNode> getNodesByProcessId(Long processId) {
        if (processId == null) {
            throw new InvalidParamException("流程ID不能为空");
        }

        LambdaQueryWrapper<BWaveProcessNode> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveProcessNode::getProcessId, processId)
                   .orderByAsc(BWaveProcessNode::getSequence);

        return this.list(queryWrapper);
    }

    @Override
    public BWaveProcessNode getNodeByProcessIdAndSequence(Long processId, Integer sequence) {
        if (processId == null) {
            throw new InvalidParamException("流程ID不能为空");
        }
        if (sequence == null) {
            throw new InvalidParamException("序号不能为空");
        }

        LambdaQueryWrapper<BWaveProcessNode> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveProcessNode::getProcessId, processId)
                   .eq(BWaveProcessNode::getSequence, sequence);

        return this.getOne(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateNodeApprovalStatus(Long nodeId, Integer approvalStatus) {
        if (nodeId == null) {
            throw new InvalidParamException("节点ID不能为空");
        }
        if (approvalStatus == null) {
            throw new InvalidParamException("审批状态不能为空");
        }

        BWaveProcessNode node = this.getById(nodeId);
        if (node == null) {
            throw new InvalidParamException("节点不存在，节点ID：" + nodeId);
        }

        node.setApprovalStatus(SfProcessStatusEnum.UN_START);
        node.setUpdateAt(LocalDateTime.now());

        this.updateById(node);
        log.info("节点审批状态更新成功，节点ID：{}，审批状态：{}", nodeId, approvalStatus);
    }

    @Override
    public List<BWaveProcessNode> getNodesByProcessIdAndSequence(Long processId, Integer sequence) {
        if (processId == null) {
            throw new InvalidParamException("流程ID不能为空");
        }
        if (sequence == null) {
            throw new InvalidParamException("序号不能为空");
        }

        LambdaQueryWrapper<BWaveProcessNode> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(BWaveProcessNode::getProcessId, processId)
                   .eq(BWaveProcessNode::getSequence, sequence);

        return this.list(queryWrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<String> applyNode(ApplyProcessNodeDTO nodeDTO) {
        // 验证操作状态是否合法
        if (!nodeDTO.getProcessStatus().isOperate()) {
            return CommonResponse.error("操作流程参数异常");
        }
        Long loginId = nodeDTO.getLoginId();
       BWaveProcessNode waveProcessNode =  getById(nodeDTO.getNodeId());
       if(ObjectUtil.isNull(waveProcessNode)){
           return CommonResponse.error("nodeId");
       }
        // 检查主流程状态
        BWaveProcess waveProcess = waveProcessService.getById(waveProcessNode.getProcessId());
        if (waveProcess.getProcessStatus().unHandle()) {
            return CommonResponse.error("流程状态异常");
        }
        if(!waveProcessNode.validNormalNode(nodeDTO.getLoginId(), waveProcess.getHandleSequence())){
            log.error("当前流程 Seq= {},Node Seq = {},Node Status = {},Node LogingId = {},Req LoginId = {},"
                    ,waveProcess.getHandleSequence(),waveProcessNode.getSequence(),waveProcessNode.getApprovalStatus()
                    ,nodeDTO.getLoginId(),waveProcessNode.getUserId());
            return CommonResponse.error("存在未完成的前置节点");
        }

        // 更新节点状态信息
        waveProcessNode.setUpdateAt(LocalDateTime.now());
        waveProcessNode.setUpdateBy(nodeDTO.getLoginId());
        waveProcessNode.setDescription(nodeDTO.getDescription());
        waveProcessNode.setApprovalStatus(nodeDTO.getProcessStatus());
        updateById(waveProcessNode);

        boolean  isComplete = false;
        // 根据审批结果进行相应处理
        switch (nodeDTO.getProcessStatus()) {
            case COMPLETED -> {
                // 节点审批通过，检查是否需要流转到下一节点
                validNextHandleNode(waveProcess, waveProcessNode, loginId);
            }
            case REJECTED -> {
                // 节点被拒绝，终止整个流程并发送通知
                waveProcess.setProcessStatus(SfProcessStatusEnum.REJECTED);
                updateBProcessSendCard(waveProcess, waveProcessNode, loginId);
            }
        }
        return CommonResponse.success();
    }

    /**
     * 处理下一个节点的流转逻辑
     *
     * @param process     当前处理的流程
     * @param processNode 当前处理的流程节点
     * @param loginId     当前操作人ID
     */
    private void validNextHandleNode(BWaveProcess process, BWaveProcessNode processNode, Long loginId) {
        // 查询当前节点序列及后续未完成的节点
        List<BWaveProcessNode> processNodeList = lambdaQuery()
                .eq(BWaveProcessNode::getProcessId, processNode.getProcessId())
                .ge(BWaveProcessNode::getSequence, processNode.getSequence())
                .ne(BWaveProcessNode::getApprovalStatus, SfProcessStatusEnum.COMPLETED)
                .orderByAsc(BWaveProcessNode::getSequence)
                .list();
        List<BWaveProcessNode> updateProcessNodeList = new ArrayList<>();

        if(CollectionUtil.isEmpty(processNodeList)){
            // 更新主流程信息
            waveProcessService.lambdaUpdate().eq(BWaveProcess::getId, processNode.getProcessId())
                    .set(BWaveProcess::getUpdateAt, processNode.getUpdateAt())
                    .set(BWaveProcess::getUpdateBy, processNode.getUpdateBy())
                    .set(BWaveProcess::getHandleSequence, processNode.getSequence())
                    .set(BWaveProcess::getProcessStatus, SfProcessStatusEnum.COMPLETED)
                    .update();
            return;
        }

        AtomicInteger handleSeqAtomic = new AtomicInteger(0);

        Integer lastSeq = processNodeList.getLast().getSequence();

        validNextHandleNode(process, processNode, loginId, processNodeList, updateProcessNodeList, handleSeqAtomic, lastSeq);
        if (CollectionUtil.isNotEmpty(updateProcessNodeList)) {
            // 批量更新后续节点状态
            waveProcessNodeMapper.batchUpdateNextNodeStatus(updateProcessNodeList);
            // 更新主流程信息
            waveProcessService.lambdaUpdate().eq(BWaveProcess::getId, processNode.getProcessId())
                    .set(BWaveProcess::getUpdateAt, processNode.getUpdateAt())
                    .set(BWaveProcess::getUpdateBy, processNode.getUpdateBy())
                    .set(BWaveProcess::getHandleSequence, handleSeqAtomic.get())
                    .update();
            // TODO: 给下一批处理人发送通知卡片
            if(handleSeqAtomic.get() > 0){
                List<Long> userIdList = processNodeList.stream()
                        .filter(item -> item.getSequence().equals(handleSeqAtomic.get())).map(BWaveProcessNode::getUserId).toList();
                sendCardMessage(process, userIdList,Boolean.FALSE);
            }
        }
    }

    public void sendCardMessage(BWaveProcess process, List<Long> userIdList,boolean updateCard) {
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            sendCardMessageIng(process, userIdList,updateCard);
        });
    }
    public void sendCardMessage(BWaveProcess process, Long userId) {
        sendCardMessage(process, Collections.singletonList(userId),Boolean.TRUE);
    }

    /**
     * 发送通知卡片消息
     *
     * @param process  流程
     * @param userIdList 接收用户ID列表
     */
    private void sendCardMessageIng(BWaveProcess process, List<Long> userIdList,boolean updateCard) {
        if (ObjectUtil.isNull(process)) {
            throw  new InvalidParamException("流程不存在");
        }
        if (updateCard) {
            rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,
                    DingCardNotifyBO.makeUpdate(Map.of("status", process.getProcessStatus().getDesc(),"status_image", process.getProcessStatus().imageName()) ,process.getId()));
        }else{
//            Map<Long, UserBasicInfoVo> basicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
            //######卡片消息转换
            // TODO: 异步发送卡片给流程发起者

/*            rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,
                    DingCardNotifyBO.makeCustom(SystemCodeEnum.OFFICE_PLATFORM,
                            dingCardMessageDTO.getCardParamsMap(),dingCardMessageDTO.getCardJsonParamsMap() ,userIdList
                            ,process.getId(),processTemplate.getCardId()));*/
            sendNewMessage(process, userIdList);
        }
    }

    public void sendNewMessage(BWaveProcess process, List<Long> userIdList) {
        String cardData = process.getCardData();
        List<CustomCardDataDTO> cardDataDTOS = JacksonUtil.jsonToList(cardData, CustomCardDataDTO.class);
        CommonResponse<SystemApiVo> systemApiVoCommonResponse = spaceFusionBasicFeignService.platformAppConfig(null, process.getSystemId());
        SystemApiVo systemApiVo = systemApiVoCommonResponse.getInfo();
        String customSystemName = systemApiVo.getName();
        // 使用makeStatusNotify方法
        DingCardNotifyBO dingCardNotifyBO = DingCardNotifyBO.makeStatusNotifyForWave(
                customSystemName,
                process.getTitle(),
                process.getProcessStatus().getDesc(), process.getProcessStatus().imageName(),
                SystemCodeEnum.getEnumByCode(systemApiVo.getSysCode()),
                process.getTitle(),
                cardDataDTOS,
                userIdList,
                DingCardRedirectEnum.CODE_WAVE_PROCESS,
                process.getId(),
                process.getSystemId()
        );

        rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG, dingCardNotifyBO);
    }

    @Override
    public void sendCardMessage(Long processId, Long userId) {
        sendCardMessage(waveProcessService.getById(processId), Collections.singletonList(userId),Boolean.FALSE);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<String> transferNode(TransferProcessNodeDTO transferProcessNodeDTO) {
        // 先查出当前节点
        BWaveProcessNode processNode = this.getById(transferProcessNodeDTO.getNodeId());
        if (ObjectUtil.isNull(processNode)) {
            throw new InvalidParamException("节点不存在");
        }
        Long processNodeUserId = processNode.getUserId();
        if (!processNodeUserId.equals(transferProcessNodeDTO.getLoginId())) {
            throw new InvalidParamException("当前用户非该节点处理人");
        }
        // 查询流程
        BWaveProcess process = waveProcessService.getById(processNode.getProcessId());
        if (!processNode.validNormalNode(transferProcessNodeDTO.getLoginId(), process.getHandleSequence())) {
            throw new InvalidParamException("存在未完成的前置节点");
        }
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        // 获取当前用户
        UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(transferProcessNodeDTO.getLoginId());
        // 转交
        boolean update = this.lambdaUpdate().eq(BWaveProcessNode::getId, processNode.getId())
                .set(BWaveProcessNode::getUserId, transferProcessNodeDTO.getTargetUserId())
                .set(BWaveProcessNode::getDescription, "转交自" + "[" + userBasicInfoVo.getNickname() + "]").update();
        if (!update) {
            throw new InvalidParamException("转交节点失败");
        }
        // 发通知，发给被转交人
        sendCardMessage(process, Arrays.asList(transferProcessNodeDTO.getTargetUserId()),Boolean.FALSE);
        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<String> rollbackNode(RollbackProcessNodeDTO rollbackProcessNodeDTO) {
        // 先查出当前节点
        BWaveProcessNode processNode = this.getById(rollbackProcessNodeDTO.getNodeId());
        if (ObjectUtil.isNull(processNode)) {
            throw new InvalidParamException("节点不存在");
        }
        Long processNodeUserId = processNode.getUserId();
        if (!processNodeUserId.equals(rollbackProcessNodeDTO.getLoginId())) {
            throw new InvalidParamException("当前用户非该节点处理人");
        }
        // 查询流程
        BWaveProcess process = waveProcessService.getById(processNode.getProcessId());
        if (!processNode.validNormalNode(rollbackProcessNodeDTO.getLoginId(), process.getHandleSequence())) {
            throw new InvalidParamException("存在未完成的前置节点");
        }
        if(SfProcessStatusEnum.COMPLETED.equals(process.getProcessStatus()) || SfProcessStatusEnum.REVOKED.equals(process.getProcessStatus())){
            throw new InvalidParamException("流程已结束，无法回退");
        }
        // 无法回退到第一层节点
        if (Integer.valueOf(2).equals(process.getHandleSequence())) {
            throw new InvalidParamException("节点无法回退第一层发起人");
        }
        // 查看上一层节点
        Integer parentSeq = process.getHandleSequence() - 1;
        List<BWaveProcessNode> parentWaveProcessNodeList = this.lambdaQuery().eq(BWaveProcessNode::getProcessId, process.getId()).eq(BWaveProcessNode::getSequence, parentSeq).list();
        if(CollectionUtil.isEmpty(parentWaveProcessNodeList)){
            throw new InvalidParamException("上一层无节点，流程错误！");
        }
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = spaceFusionBasicFeignService.userBasicMap().getInfo();
        // 获取当前用户
        UserBasicInfoVo userBasicInfoVo = userBasicInfoVoMap.get(rollbackProcessNodeDTO.getLoginId());
        List<BWaveProcessNode> newParentWaveProcessNodeList = parentWaveProcessNodeList.stream()
                .filter(bWaveProcessNode -> Objects.nonNull(bWaveProcessNode.getUpdateBy()))
                .map(bWaveProcessNode -> {
                bWaveProcessNode.setApprovalStatus(SfProcessStatusEnum.IN_PROGRESS);
                bWaveProcessNode.setUpdateAt(null);
                bWaveProcessNode.setUpdateBy(null);
                bWaveProcessNode.setDescription("来自"+"["+userBasicInfoVo.getNickname()+"]"+"的审批回退");
                return bWaveProcessNode;
            }).toList();
        List<BWaveProcessNode> newParentWaveProcessNodeListNotApproval =parentWaveProcessNodeList.stream().filter(bWaveProcessNode -> Objects.isNull(bWaveProcessNode.getUpdateBy()))
                .map(bWaveProcessNode -> {
                    bWaveProcessNode.setApprovalStatus(SfProcessStatusEnum.IN_PROGRESS);
                    bWaveProcessNode.setDescription("来自"+"["+userBasicInfoVo.getNickname()+"]"+"的审批回退");
                    return bWaveProcessNode;
                }).toList();
        // 存在部分或签的同一层的用户未审批的，直接改状态
        if(CollectionUtil.isNotEmpty(newParentWaveProcessNodeListNotApproval)){
            newParentWaveProcessNodeList.addAll(newParentWaveProcessNodeListNotApproval);
        }
        boolean updatedBatch = this.updateBatchById(newParentWaveProcessNodeList);
        if (!updatedBatch) {
            throw new InvalidParamException("回退节点失败1");
        }
        // 更新当前节点
        processNode.setApprovalStatus(SfProcessStatusEnum.UN_START);
        processNode.setUpdateAt(null);
        processNode.setUpdateBy(null);
        processNode.setDescription(null);
        boolean updateOne = this.updateById(processNode);
        if (!updateOne) {
            throw new InvalidParamException("回退节点失败3");
        }

        boolean update = waveProcessService.lambdaUpdate().eq(BWaveProcess::getId, process.getId())
                .set(BWaveProcess::getHandleSequence, parentSeq).update();
        if (!update) {
            throw new InvalidParamException("回退节点失败2");
        }
        List<Long> notifyUserIdList = parentWaveProcessNodeList.stream().map(BWaveProcessNode::getUserId).toList();
        // 发通知，发给上一层所有人
        sendCardMessage(process, notifyUserIdList,Boolean.FALSE);
        return CommonResponse.success();
    }

    private void validNextHandleNode(BWaveProcess process, BWaveProcessNode processNode, Long loginId, List<BWaveProcessNode> processNodeList, List<BWaveProcessNode> updateProcessNodeList, AtomicInteger handleSeqAtomic,Integer lastSeq) {
        // 筛选同序列未完成的节点
        List<BWaveProcessNode> curSeqProcessNodeList = findCurSeqProcessNode(processNodeList, processNode.getSequence());

        // 当前节点已经处理完成，或者是或签
        if (CollectionUtil.isEmpty(curSeqProcessNodeList)
                || SfNodeApplyEnum.OR_APPLY.equals(processNode.getApplyType())) {

            // 当前序列节点都已完成，处理后续节点
            List<BWaveProcessNode> nextSeqProcessNodeList =  handleNextProcessNode(process, processNode, loginId, processNodeList, handleSeqAtomic, lastSeq);

            if(CollectionUtil.isEmpty(nextSeqProcessNodeList)){
                return;
            }

            BWaveProcessNode firstWaveProcessNode = nextSeqProcessNodeList.getFirst();
            handleSeqAtomic.set(firstWaveProcessNode.getSequence());
            AtomicReference<Integer> completedNodeAtomic = new AtomicReference<>();
            nextSeqProcessNodeList.forEach(item -> {
                //存在同一个审批人的情况，自动过审批,如果或签或者是抄送的，直接过流程
                if (item.getUserId().equals(loginId) || DingTalkNodeTypeEnum.NOTIFIER.equals(item.getApprovalType())) {
                    item.sendCCMsg(this, process);
                    completedNodeAtomic.set(item.getSequence());
                    item.setUpdateAt(LocalDateTime.now());
                    item.setUpdateBy(loginId);
                    item.setApprovalStatus(SfProcessStatusEnum.COMPLETED);
                } else {
                    item.setApprovalStatus(SfProcessStatusEnum.IN_PROGRESS);
                }
            });

            //如果是与签，只有一个节点，才允许找下一个SEQ 或者是或签
            if(SfNodeApplyEnum.OR_APPLY.equals(firstWaveProcessNode.getApplyType())
                    ||  ((SfNodeApplyEnum.AND_APPLY.equals(firstWaveProcessNode.getApplyType()))
                    && nextSeqProcessNodeList.size() == 1)){
            }
            else{
                completedNodeAtomic.set(null);
            }
            //如果当前节点，默认已经完成
            if (ObjectUtil.isNotNull(completedNodeAtomic.get())) {
                //递归查找
                validNextHandleNode(process, firstWaveProcessNode, loginId, processNodeList, updateProcessNodeList, handleSeqAtomic,lastSeq);
            } else if(lastSeq.equals(firstWaveProcessNode.getSequence())){
                handleNextProcessNode(process, processNode, loginId, processNodeList, handleSeqAtomic, lastSeq);
            }
            updateProcessNodeList.addAll(nextSeqProcessNodeList);
        }
    }

    private List<BWaveProcessNode>  handleNextProcessNode(BWaveProcess process,BWaveProcessNode processNode, Long loginId, List<BWaveProcessNode> processNodeList, AtomicInteger handleSeqAtomic, Integer sequence ) {
        List<BWaveProcessNode> nextSeqProcessNodeList = findCurSeqProcessNode(processNodeList, processNode.getSequence()+1);
        if (CollectionUtil.isEmpty(nextSeqProcessNodeList)) {
            // 无后续节点，流程结束
            process.setProcessStatus(SfProcessStatusEnum.COMPLETED);
            //改变住流程的状态
            updateBProcessSendCard(process, processNode, loginId);
            handleSeqAtomic.set(-1);
        }
        return nextSeqProcessNodeList;
    }


    private List<BWaveProcessNode> findCurSeqProcessNode(List<BWaveProcessNode> processNodeList, Integer sequence) {
        return processNodeList.stream()
                .filter(item -> item.getSequence().equals(sequence)
                        && !item.getApprovalStatus().equals(SfProcessStatusEnum.COMPLETED))
                .toList();
    }

    /**
     * 更新流程状态并发送通知卡片
     *
     * @param processNode 当前处理的流程节点
     * @param loginId     当前操作人ID
     */
    private void updateBProcessSendCard(BWaveProcess process, BWaveProcessNode processNode, Long loginId) {
        // 更新主流程状态
        waveProcessService.lambdaUpdate().eq(BWaveProcess::getId, processNode.getProcessId())
                .set(BWaveProcess::getProcessStatus, processNode.getApprovalStatus())
                .set(BWaveProcess::getUpdateAt, processNode.getUpdateAt())
                .set(BWaveProcess::getHandleSequence, 0)
                .set(BWaveProcess::getUpdateBy, loginId)
                .update();
        // TODO: 异步发送卡片给流程发起者
        sendCardMessage(process, process.getCreateBy());
    }

}
