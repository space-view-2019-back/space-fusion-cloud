package com.wfms.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.annotation.SatPermission;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.bo.process.ProcessCallbackBO;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.ResponseEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.core.model.bo.CommonResponse;
import com.sf.mq.service.IRocketMQService;
import com.wfms.bo.ProcessNodeQueueTimeCalc;
import com.wfms.bo.node.ProcessNodeInfo;
import com.wfms.bo.node.ProcessNodeLink;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.dto.node.QueryNodePageDTO;
import com.wfms.dto.process.*;
import com.wfms.dto.remoteProcess.ProcessCallbackDTO;
import com.wfms.dto.user.ValidateProcessDTO;
import com.wfms.dto.work.QueryNodeListDTO;
import com.wfms.entity.*;
import com.wfms.enums.*;
import com.sf.core.exception.InvalidParamException;
import com.wfms.factory.CachedThreadPoolSingleton;
import com.wfms.entity.BTechGroup;
import com.wfms.service.*;
import com.wfms.service.feign.SpaceFusionBasicFeignService;
import com.wfms.service.feign.SpaceFusionOfficePlatformFeignService;
import com.wfms.util.CommonUtil;
import com.wfms.util.JacksonUtil;
import com.wfms.util.TimeNumberConverUtil;
import com.wfms.vo.ProcessNodeRefVo;
import com.wfms.vo.node.ShowNodePageVo;
import com.wfms.vo.process.NodeJoinVo;
import com.wfms.vo.process.ProcessNodeVo;
import com.wfms.vo.process.ProcessTimeVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/processNode")
@Api(tags = "流程节点相关接口")
@SatPermission(apiDesc = "流程节点相关接口")
public class ProcessNoteController {

//    @Autowired
//    private ISUserService userService;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IBProcessService processService;

    @Autowired
    private IBProcessNodeService processNodeService;

    @Autowired
    private IRNodeJoinService nodeJoinService;

    @Autowired
    private ISProcessNodeLogService processNodeLogService;

    @Autowired
    private ProcessController processController;

    @Autowired
    private ISWorkTimeRecordService workTimeRecordService;

    @Autowired
    private SpaceFusionOfficePlatformFeignService spaceFusionOfficePlatformFeignService;

    @Autowired
    private IBTechGroupService techGroupService;

    @Autowired
    public IRocketMQService rocketMQService;

    @PostMapping("/getNodeTime")
    @ApiOperation(value = "获取节点更新时间")
    @SatPermission(apiDesc = "获取节点更新时间")
    public CommonResponse<String> getNodeTime(@ApiParam(value = "流程节点ID", required = true) @RequestParam("processNodeId") Long processNodeId) {
        BProcessNode processNode = processNodeService.getById(processNodeId);
        if (ObjectUtil.isEmpty(processNode)) {
            return CommonResponse.error(processNodeId + "ID错误");
        }
        return CommonResponse.success(LocalDateTimeUtil.format(processNode.getUpdateTime(), DatePattern.NORM_DATETIME_PATTERN));
    }

    /**
     * 获取流程列表
     */
    @PostMapping("/getList")
    @ApiOperation(value = "获取流程节点列表")
    @SatPermission(apiDesc = "获取流程节点列表")
    public CommonResponse<ProcessNodeVo> getList(@Valid @RequestBody QueryNodeListDTO queryDTO) {
        Long processId = null;
        if (!queryDTO.isNode()) {
            BProcess process = processService.lambdaQuery().select(BProcess::getId).eq(BProcess::getId, queryDTO.getDataId()).one();
            if (ObjectUtil.isNull(process)) {
                return CommonResponse.errorID();
            }
            processId = process.getId();
        } else {
            BProcessNode processNode = processNodeService.lambdaQuery().select(BProcessNode::getProcessId).eq(BProcessNode::getId, queryDTO.getDataId()).one();
            if (ObjectUtil.isNull(processNode)) {
                return CommonResponse.errorID();
            }
            processId = processNode.getProcessId();
        }
        ProcessNodeQueueTimeCalc queueCalc = ProcessNodeQueueTimeCalc.makeLinkList(processId);
        ProcessNodeInfo cardNodeItem = queueCalc.getProcessNodeLink().getHead();
        ProcessNodeVo processNodeVo = new ProcessNodeVo();

        if (ObjectUtil.isNotNull(cardNodeItem)) {
            Map<Long, List<NodeJoinVo>> processNameMap = nodeJoinService.getNodeJoinMap(processId);
            while (cardNodeItem != null) {
                ProcessNodeDataDTO mainData = cardNodeItem.getProcessNode().transDTO(processNameMap);
                processNodeVo.getNodeList().add(mainData);
                appendProcessNodeData(processNameMap, cardNodeItem, mainData, queryDTO);
                cardNodeItem = cardNodeItem.getNextNode();
            }
            if (processNodeVo.getNodeList().size() == 1) {
                // 需要先判断是不是里程碑
                if(!ProcessNodeTypeEnum.MILEPOST.equals(queueCalc.getProcessNodeLink().getHead().getProcessNode().getNodeType())){
                    CommonUtil.putDayTotal(queueCalc.getProcessNodeLink().getHead().getProcessNode().getScheduledStartTime(), queueCalc.getProcessNodeLink().getHead().getProcessNode().getScheduledEndTime(), processNodeVo);
                } else {
                    processNodeVo.putData(0, 0, 0);
                }
            } else {
                // 拿出所有数据算，因为要过滤里程碑
                List<BProcessNode> bProcessNodeListOrgin = processNodeService.lambdaQuery().eq(BProcessNode::getProcessId, processId).list();
                // 拿到预计最早开始时间最小值，拿到预计最早开始时间最大值
                List<BProcessNode>  bProcessNodeListFilterMile = bProcessNodeListOrgin.stream().filter(bProcessNode -> !ProcessNodeTypeEnum.MILEPOST.equals(bProcessNode.getNodeType())).collect(Collectors.toList());
                if(CollectionUtil.isNotEmpty(bProcessNodeListFilterMile)){
                    BProcessNode minNode = bProcessNodeListFilterMile.stream().min(Comparator.comparing(BProcessNode::getScheduledStartTime)).orElse(null);
                    BProcessNode maxNode = bProcessNodeListFilterMile.stream().max(Comparator.comparing(BProcessNode::getScheduledEndTime)).orElse(null);;
                    CommonUtil.putDayTotal(minNode.getScheduledStartTime(), maxNode.getScheduledEndTime(), processNodeVo);
                } else {
                    processNodeVo.putData(0, 0, 0);
                }
//                CommonUtil.putDayTotal(queueCalc.getProcessNodeLink().getHead().getProcessNode().getScheduledStartTime(), queueCalc.getProcessNodeLink().getTail().getProcessNode().getScheduledEndTime(), processNodeVo);
            }
        }
        return CommonResponse.success(processNodeVo);
    }

    private void appendProcessNodeData(Map<Long, List<NodeJoinVo>> processNameMap, ProcessNodeInfo parentNodeInfo, ProcessNodeDataDTO parentDataDto, QueryNodeListDTO queryDTO) {
        ProcessNodeLink childNodeLink = parentNodeInfo.getChildNodeLink();
        if (ObjectUtil.isNotNull(childNodeLink)) {
            ProcessNodeInfo dtldNodeItem = childNodeLink.getHead();
            while (dtldNodeItem != null) {
                ProcessNodeDataDTO dtlDataDto = dtldNodeItem.getProcessNode().transDTO(processNameMap);
                appendProcessNodeData(processNameMap, dtldNodeItem, dtlDataDto, queryDTO);
                dtlDataDto.setJoin(queryDTO.isJoin(dtlDataDto.getId()));
                parentDataDto.getChildren().add(dtlDataDto);
                dtldNodeItem = dtldNodeItem.getNextNode();
            }
        }
    }

    private void addChildrenNode(BProcessNode prentNode, BProcessNode breachNode, LocalDateTime now, Long curUserId, List<BProcessNode> updateNodeList, List<SaveProcessNodeDTO> childrenList) {
        if (CollectionUtil.isNotEmpty(childrenList)) {
            AtomicReference<BProcessNode> nodeRef = new AtomicReference();
            childrenList.forEach(nodeItem -> {
                nodeItem.setParentId(prentNode.getId());
                BProcessNode preGroupNode = nodeRef.get();
                BProcessNode groupProcessNode = addProcessNode(preGroupNode, now, curUserId, updateNodeList, nodeItem);
                if (ObjectUtil.isNotNull(preGroupNode)) {
                    preGroupNode.setNextNodeId(groupProcessNode.getId());
                }
                nodeRef.set(groupProcessNode);
                groupProcessNode.setBranchId(breachNode.getId());
                /* 添加CARD */
                addChildrenNode(groupProcessNode, breachNode, now, curUserId, updateNodeList, nodeItem.getChildren());
            });
        }
    }

    private BProcessNode addProcessNode(BProcessNode preNode, LocalDateTime now, Long curUserId, List<BProcessNode> processNodeList, SaveProcessNodeDTO dataDTO) {
        BProcessNode processNode = new BProcessNode();
        BeanUtil.copyProperties(dataDTO, processNode);
        processNode.setId(IdUtil.getSnowflake().nextId());
        processNode.setUpdateUserId(curUserId);
        processNode.setUpdateTime(now);
        processNode.setCreateUserId(curUserId);
        processNode.setCreateTime(now);
        processNode.setApplyUserId(dataDTO.getApproveUserId());
        processNode.setNodeStatus(ProcessNodeStatusEnum.UN_START);
        processNode.setWorkDuration(0);
        processNodeList.add(processNode);
        if (StrUtil.isBlank(processNode.getName())) {
            processNode.setName(processNode.getGroupType().getDesc() + processNode.getId().toString().substring(14));
        }
        if (ObjectUtil.isNotNull(preNode)) {
            processNode.setPreNodeId(preNode.getId());
        }
        return processNode;
    }

    @PostMapping("/saveNode")
    @ApiOperation(value = "添加流程节点")
    @SatPermission(apiDesc = "添加流程节点")
    public CommonResponse<?> saveNode(@Valid @RequestBody SaveProcessNodeDTO dataDTO) {
        processService.validateProcessTime(new ValidateProcessDTO(dataDTO.getProcessId(), dataDTO.getProcessTime()));
        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now().withNano(0);

        BProcessNode preNode = null;
        if (ObjectUtil.isNotNull(dataDTO.getPreNodeId())) {
            preNode = processNodeService.getById(dataDTO.getPreNodeId());
            if (ObjectUtil.isNull(preNode)) {
                return CommonResponse.error("前置节点错误。。");
            }
        }
        List<BProcessNode> updateNodeList = new ArrayList<>();
        BProcessNode processNode = addProcessNode(preNode, now, curUserId, updateNodeList, dataDTO);
        if (ObjectUtil.isNotNull(preNode)) {
            if (ObjectUtil.isNotNull(preNode.getNextNodeId())) {
                //节点插入在中间
                BProcessNode nextNode = processNodeService.getById(preNode.getNextNodeId());
                nextNode.setPreNodeId(processNode.getId());
                processNode.setNextNodeId(nextNode.getId());
                updateNodeList.add(nextNode);
            } else {
                //节点插入在最后的尾部
                processNode.setPreNodeId(preNode.getId());
            }
            preNode.setNextNodeId(processNode.getId());
            updateNodeList.add(preNode);

        } else {
            //首节点，校验库里是否还存在首节点
            BProcessNode nextNode = processNodeService.lambdaQuery().eq(BProcessNode::getProcessId, dataDTO.getProcessId())
                    .eq(ObjectUtil.isNotNull(dataDTO.getParentId()), BProcessNode::getParentId, dataDTO.getParentId())
                    .isNull(ObjectUtil.isNull(dataDTO.getParentId()), BProcessNode::getParentId)
                    .isNull(BProcessNode::getPreNodeId).one();
            if (ObjectUtil.isNotNull(nextNode)) {
                //在节点最前方插入
                nextNode.setPreNodeId(processNode.getId());
                processNode.setNextNodeId(nextNode.getId());
                updateNodeList.add(nextNode);
            }
        }
        //就是分支的节点，需要进行时间修复
       /* if (ProcessNodeGroupTypeEnum.CARD.equals(processNode.getGroupType())
                && ObjectUtil.isNotNull(processNode.getParentId())
                && ObjectUtil.isNotNull(preNode)) {
            preNode.setScheduledLastStartTime(preNode.getScheduledStartTime());
            preNode.setScheduledLastEndTime(preNode.getScheduledEndTime());
            updateNodeList.add(preNode);
        }*/
        /* BRANCH 含有子节点 */
        if (ProcessNodeGroupTypeEnum.BRANCH.equals(dataDTO.getGroupType())
                || ProcessNodeGroupTypeEnum.GROUP.equals(dataDTO.getGroupType())) {
            /* 添加 GROUP */
            addChildrenNode(processNode, processNode, now, curUserId, updateNodeList, dataDTO.getChildren());
        }
        // 更新流程状态
        ProcessNodeGroupTypeEnum groupType = dataDTO.getGroupType();
        boolean isNewStart = groupType == ProcessNodeGroupTypeEnum.CARD
                || groupType == ProcessNodeGroupTypeEnum.BRANCH
                || groupType == ProcessNodeGroupTypeEnum.GROUP;

        // 只更新更新时间
        processService.lambdaUpdate()
                .eq(BProcess::getId, dataDTO.getProcessId())
                .set(BProcess::getUpdateTime, now)
                .update();

        processNodeService.saveOrUpdateBatch(updateNodeList);
        ProcessTimeVo timeVo = processService.getEndTime(now, dataDTO.getProcessId());
        return CommonResponse.success(updateNodeList.stream().filter(item -> ObjectUtil.isNotNull(item.getFakeId())).collect(Collectors.toMap(item -> item.getFakeId(), item -> new ProcessNodeRefVo(item.getId(), item.getUpdateTime(), timeVo))));
    }


    @ApiOperation(value = "节点关联")
    @PostMapping("/joinNode")
    @SatPermission(apiDesc = "节点关联")
    public CommonResponse<?> joinNode(@Valid @RequestBody JoinNodeDTO dataDTO) {
        Map<Long, BProcessNode> nodeMap = processNodeService.lambdaQuery()
                .ne(BProcessNode::getNodeType, ProcessNodeTypeEnum.MILEPOST)
                .eq(BProcessNode::getAccessStatus, CommonUtil.ACCESS_CODE)
                .in(BProcessNode::getId, Arrays.asList(dataDTO.getNodeId(), dataDTO.getJoinNodeId()))
                .list().stream().collect(Collectors.toMap(BProcessNode::getId, e -> e));
        if (CollectionUtil.isEmpty(nodeMap)
                || nodeMap.size() != 2) {
            return CommonResponse.errorID();
        }
        BProcessNode mainNode = nodeMap.get(dataDTO.getNodeId());
        if (ProcessNodeStatusEnum.unEdit(mainNode.getNodeStatus())) {
            return CommonResponse.errorEdit();
        }
        /* 当前节点已经关联的ID */
        if (dataDTO.isAdd()) {
            //判断当前节点是否被关联或已经关联
            if (!nodeJoinService.canJoinNode(dataDTO.getNodeId(), dataDTO.getJoinNodeId())) {
                return CommonResponse.error("当前节点已关联流程，禁止关联");
            }
            nodeJoinService.save(dataDTO.transJoin(mainNode.getProcessId()));
        } else {
            nodeJoinService.lambdaUpdate().eq(RNodeJoin::getNodeId, dataDTO.getNodeId())
                    .eq(RNodeJoin::getTarNodeId, dataDTO.getJoinNodeId())
                    .eq(RNodeJoin::getJoinType, NodeJoinType.JOIN_NODE).remove();
        }
        nodeJoinService.calcNodeJoinInfo(mainNode, dataDTO.isAdd());
        return CommonResponse.success();
    }

    @PostMapping("/assign")
    @ApiOperation(value = "分配节点")
    @SatPermission(apiDesc = "分配节点")
    public CommonResponse<?> assignNode(@RequestBody QueryNodePageDTO pageDTO) {
        // 可以看到我的分配节点的状态
        pageDTO.setApply(false);
        pageDTO.setUserId(SpaceFusionStpUtil.getLoginId());
        Page<BProcessNode> processNodeIPage = processNodeService.listPage(pageDTO);
        com.sf.core.model.bo.CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMap = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userBasicMap.getInfo();
        List<ShowNodePageVo> showNodePageVos = processNodeIPage.getRecords().stream().map(item -> item.transVo(userBasicInfoVoMap)).collect(Collectors.toList());
        return CommonResponse.success(CommonUtil.copyPage(processNodeIPage, showNodePageVos));
    }

    @PostMapping("/apply")
    @ApiOperation(value = "审批节点")
    @SatPermission(apiDesc = "审批节点")
    public CommonResponse<?> applyNode(@RequestBody QueryNodePageDTO pageDTO) {
        pageDTO.setApply(true);
        pageDTO.setUserId(SpaceFusionStpUtil.getLoginId());
        Page<BProcessNode> processNodeIPage = processNodeService.listPage(pageDTO);
        com.sf.core.model.bo.CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMap = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userBasicMap.getInfo();
        List<ShowNodePageVo> showNodePageVos = processNodeIPage.getRecords().stream().map(item -> item.transVo(userBasicInfoVoMap)).collect(Collectors.toList());
        // 可以看到我的分配节点的状态
        return CommonResponse.success(CommonUtil.copyPage(processNodeIPage, showNodePageVos));
    }

    @PostMapping("/complete")
    @ApiOperation(value = "已审批节点")
    @SatPermission(apiDesc = "已审批节点")
    public CommonResponse<?> completeNode(@RequestBody QueryNodePageDTO pageDTO) {
        pageDTO.setComplete(true);
        pageDTO.setUserId(SpaceFusionStpUtil.getLoginId());
        Page<BProcessNode> processNodeIPage = processNodeService.listPage(pageDTO);
        com.sf.core.model.bo.CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMap = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userBasicMap.getInfo();
        List<ShowNodePageVo> showNodePageVos = processNodeIPage.getRecords().stream().map(item -> item.transVo(userBasicInfoVoMap)).collect(Collectors.toList());
        // 可以看到我的分配节点的状态
        return CommonResponse.success(CommonUtil.copyPage(processNodeIPage, showNodePageVos));
    }

    /**
     * 节点详情
     */
    @PostMapping("/nodeDetail")
    @ApiOperation(value = "节点详情")
    @SatPermission(apiDesc = "节点详情")
    public CommonResponse<BProcessNode> nodeDetail(@RequestParam("processNodeId") Long processNodeId) {
        BProcessNode processNode = processNodeService.lambdaQuery().eq(BProcessNode::getId, processNodeId).one();
        return CommonResponse.success(processNode);
    }

    @PostMapping("/joinProcess")
    @ApiOperation(value = "流程关联")
    @SatPermission(apiDesc = "流程关联")
    public CommonResponse<?> joinProcess(@Valid @RequestBody JoinProcessDTO dataDTO) {
        BProcessNode processNode = processNodeService.getById(dataDTO.getNodeId());
        if (ObjectUtil.isNull(processNode)) {
            log.info("节点异常");
            return CommonResponse.errorID();
        }
        if (ProcessNodeStatusEnum.unEdit(processNode.getNodeStatus())) {
            return CommonResponse.errorEdit();
        }
        RNodeJoin nodeJoin = nodeJoinService.lambdaQuery().eq(RNodeJoin::getNodeId, processNode.getId()).eq(RNodeJoin::getJoinType, NodeJoinType.JOIN_PROCESS).one();
        LocalDateTime now = LocalDateTime.now();
        if (ObjectUtil.isNotNull(dataDTO.getProcessData())) {
            //防止前端时间信息误传
            if (!processNode.getScheduledStartTime().equals(dataDTO.getProcessData().getStartTime())) {
                log.info("节点时间和流程的起始时间不一致");
                return CommonResponse.error("节点时间和流程的起始时间不一致");
            }
            BProcess process = processService.getById(processNode.getProcessId());
            if (!process.getHolidayCfg().equals(JacksonUtil.toJsonString(dataDTO.getProcessData().getHolidayCfg()))) {
                return CommonResponse.error("节假日设置必须一致！！！");
            }
            if (ObjectUtil.isNotNull(nodeJoin)) {
                log.info("节点已经绑定节点");
                return CommonResponse.errorID();
            }
            dataDTO.getProcessData().setJoinUseNodeId(dataDTO.getNodeId());
/*            dataDTO.getProcessData().setStartTime(processNode.getScheduledStartTime());
            dataDTO.getProcessData().setEndTime(processNode.getScheduledLastEndTime());*/
            CommonResponse<BProcess> response = processController.saveOrUpdate(dataDTO.getProcessData());
            if (response.isStatus()) {
                BProcess joinProcess = response.getInfo();
                RNodeJoin addNodeJoin = RNodeJoin.makeJoinProcess(processNode.getId(), joinProcess.getId(), processNode.getProcessId());
                nodeJoinService.save(addNodeJoin);
                processNodeService.lambdaUpdate().eq(BProcessNode::getId, processNode.getId()).set(BProcessNode::getUpdateTime, now).update();
                //节点重置
                if (processNode.getWorkDuration() > 0) {
                    ProcessNodeQueueTimeCalc.makeCalcHour(0, processNode).startCalc();
                }
                //####还没有清除被关联的信息！！！
                return CommonResponse.success(new ProcessNodeRefVo(joinProcess.getId(), now, new ProcessTimeVo(joinProcess)));
            }
            return response;
        } else if (ObjectUtil.isNotNull(nodeJoin)) {
            nodeJoinService.removeById(nodeJoin);
            processService.removeProcessInfo(nodeJoin.getTarNodeId());
            if (processNode.getWorkDuration() > 0) {
                ProcessNodeQueueTimeCalc.makeCalcHour(0, processNode).startCalc();
            }
        }
        return CommonResponse.success();
    }

    @PostMapping("/setNodeAccess")
    @ApiOperation(value = "设置节点接入状态")
    @SatPermission(apiDesc = "设置节点接入状态")
    public CommonResponse<ProcessTimeVo> setNodeAccess(@Valid @RequestBody SetNodeAccessDTO dataDTO) {
        BProcessNode processNode = processNodeService.getById(dataDTO.getNodeId());
        if (ObjectUtil.isNull(processNode)
                || !ProcessNodeGroupTypeEnum.CARD.equals(processNode.getGroupType())
                || ProcessNodeTypeEnum.MILEPOST.equals(processNode.getNodeType())) {
            return CommonResponse.errorID();
        }
        //避免传参错误，进行重复计算
        if (dataDTO.getAccessStatus().equals(processNode.getAccessStatus())) {
            return CommonResponse.success();
        }
        long joinCount = nodeJoinService.lambdaQuery().eq(RNodeJoin::getTarNodeId, processNode.getId()).count();
        if (joinCount > 0) {
            return CommonResponse.error("节点已被关联,禁止【取消】接入状态");
        }
        if (!CommonUtil.isAccess(dataDTO.getAccessStatus())
                && !ProcessNodeTypeEnum.MILEPOST.equals(processNode.getNodeType())) {
            long checkCount = processNodeService.lambdaQuery()
                    .eq(BProcessNode::getProcessId, processNode.getProcessId())
                    .eq(ObjectUtil.isNotNull(processNode.getParentId()), BProcessNode::getParentId, processNode.getParentId())
                    .eq(BProcessNode::getAccessStatus, CommonUtil.ACCESS_CODE).ne(BProcessNode::getNodeType, ProcessNodeTypeEnum.MILEPOST).count();
            if (checkCount == 1) {
                return CommonResponse.error("只剩一个有效节点，禁止【取消】接入状态");
            }
        }
        processNodeLogService.save(processNodeLogService.saveProcessNodeLog(processNode, dataDTO.getAccessStatus().longValue(), ProcessNodeLogTypeEnum.ACCESS_STATUS));
        //如果是由不介入转介入，这里为了方便计算，先更改状态
        if (CommonUtil.isAccess(dataDTO.getAccessStatus())) {
            processNodeService.lambdaUpdate().eq(BProcessNode::getId, dataDTO.getNodeId()).set(BProcessNode::getAccessStatus, dataDTO.getAccessStatus()).update();
        }
        return CommonResponse.success(ProcessNodeQueueTimeCalc.makeCalcAccess(dataDTO.getAccessStatus(), processNode).startCalc());
    }


    @PostMapping("/updateNode")
    @ApiOperation(value = "更新节点")
    @SatPermission(apiDesc = "更新节点")
    public CommonResponse<?> updateNode(@Valid @RequestBody UpdateProcessNodeDTO dataDTO) {
        /*  修改  */
        BProcessNode processNode = processNodeService.lambdaQuery()
                .eq(BProcessNode::getId, dataDTO.getId()).one();
        if (ObjectUtil.isNull(processNode)) {
            return CommonResponse.errorID();
        }
        LocalDateTime now = LocalDateTime.now();
        processNode.setUpdateTime(now);

        com.sf.core.model.bo.CommonResponse<Map<Long, UserBasicInfoVo>> userBasicMap = spaceFusionBasicFeignService.userBasicMap();
        Map<Long, UserBasicInfoVo> userBasicInfoVoMap = userBasicMap.getInfo();

        // 校验专业组ID并同步缓存字段
        if (ObjectUtil.isNotNull(dataDTO.getTechGroupId())) {
            BTechGroup techGroup = techGroupService.getValidById(dataDTO.getTechGroupId());
            if (ObjectUtil.isNull(techGroup)) {
                return CommonResponse.error("专业组ID不存在");
            }
            processNode.setTechGroupId(dataDTO.getTechGroupId());
            processNode.setTechGroup(techGroup.getTechGroup());
        }
        List<SProcessNodeLog> processNodeLogList = new ArrayList<>();
        if (ObjectUtil.isNotNull(dataDTO.getDutyUserId())) {
            UserBasicInfoVo dutyUser = userBasicInfoVoMap.get(dataDTO.getDutyUserId());
            if (ObjectUtil.isNull(dutyUser)) {
                return CommonResponse.error("用户ID错误");
            }
            if (ObjectUtil.notEqual(dataDTO.getDutyUserId(), processNode.getHandleUserId())) {
                processNodeLogList.add(processNodeLogService.saveProcessNodeLog(processNode, dataDTO.getDutyUserId(), ProcessNodeLogTypeEnum.HANDLE_USER_CHANGE));
            }
            processNode.setHandleUserId(dataDTO.getDutyUserId());
            processNode.setHandleUser(dutyUser.getNickname());
        }
        if (ObjectUtil.isNotNull(dataDTO.getApproveUserId())) {
            if (ObjectUtil.isNull(userBasicInfoVoMap.get(dataDTO.getApproveUserId()))) {
                return CommonResponse.error("用户ID错误");
            }
            if (ObjectUtil.notEqual(dataDTO.getApproveUserId(), processNode.getApplyUserId())) {
                processNodeLogList.add(processNodeLogService.saveProcessNodeLog(processNode, dataDTO.getApproveUserId(), ProcessNodeLogTypeEnum.APPLY_USER_CHANGE));
            }
            processNode.setApplyUserId(dataDTO.getApproveUserId());
        }
        dataDTO.transEty(processNode);
        if (CollectionUtil.isNotEmpty(processNodeLogList)) {
            processNodeLogService.saveBatch(processNodeLogList);
        }
        processNodeService.updateById(processNode);
        return CommonResponse.success(new ProcessNodeRefVo(dataDTO.getId(), now));
    }

    /**
     * 流程节点操作
     */
    @PostMapping("/operation")
    @ApiOperation(value = "流程节点操作")
    @SatPermission(apiDesc = "流程节点操作")
    public CommonResponse<?> operation(@Valid @RequestBody ProcessNodeOperationDTO dataDTO) {

        Long curUserId = SpaceFusionStpUtil.getLoginId();
        LocalDateTime now = LocalDateTime.now();
        BProcessNode processNode = processNodeService.lambdaQuery().eq(BProcessNode::getId, dataDTO.getNodeId()).ne(BProcessNode::getNodeStatus, dataDTO.getNodeStatus()).eq(BProcessNode::getGroupType, ProcessNodeGroupTypeEnum.CARD).last(SystemGlobalConstant.LAST_ONE).one();
        if (ObjectUtil.isEmpty(processNode)) {
            return CommonResponse.error("ID错误");
        }
        /* 先判断权限是否足够 */
        Boolean isCommon = SpaceFusionStpUtil.isCommonUser();
        if (isCommon) {
            if (ProcessNodeStatusEnum.START.equals(dataDTO.getNodeStatus())
                    || ProcessNodeStatusEnum.APPLY.equals(dataDTO.getNodeStatus())) {
                if (!processNode.getHandleUserId().equals(curUserId)) {
                    return CommonResponse.error("暂无权限操作节点");
                }
            }
            if (ProcessNodeStatusEnum.REJECT.equals(dataDTO.getNodeStatus())
                    || ProcessNodeStatusEnum.COMPLETE.equals(dataDTO.getNodeStatus())) {
                if (!processNode.getApplyUserId().equals(curUserId)) {
                    return CommonResponse.error("暂无权限操作节点");
                }
            }
        }
        BProcess process = processService.getById(processNode.getProcessId());
        if (process.getStatus().equals(ProcessNodeStatusEnum.STOP)) {
            return CommonResponse.error("主流程已终止，禁止操作节点");
        }
        switch (dataDTO.getNodeStatus()) {
            /*   开始，设置时间开始时间   */
            case START:
                if (isCommon && !ProcessNodeStatusEnum.UN_START.equals(processNode.getNodeStatus())) {
                    return CommonResponse.error("节点状态为" + processNode.getNodeStatus().getDesc() + "，禁止启动!!!");
                }
                processNode.setActualStartTime(now);
                LocalDateTime scheduledLastStartTimeDayEnd = processNode.getScheduledLastStartTime().toLocalDate().atTime(LocalTime.MAX);
                if (processNode.getActualStartTime().isAfter(scheduledLastStartTimeDayEnd)) {
                    if (StrUtil.isBlank(dataDTO.getDescription())) {
                        return new CommonResponse<>(
                                false,
                                ResponseEnum.FAILED,
                                "节点延迟的理由必须填写",
                                "needToWriteDelayDescription"
                        );
                    }
                    processNode.setDelayDescription(dataDTO.getDescription());
                    processNode.setIsDelay(true);
                } else {
                    processNode.setDescription(null);
                    processNode.setDelayDescription(StrUtil.EMPTY);
                }
                /* 设置主流程的开始 */
                if (!ProcessNodeStatusEnum.START.equals(process.getStatus())) {
                    process.setStatus(ProcessNodeStatusEnum.START);
                    processService.updateById(process);
                }
                break;
            /*   完成，设置时间结束时间   */
            case COMPLETE:
/*                if (isCommon && !ProcessNodeStatusEnum.APPLY.equals(processNode.getNodeStatus())) {
                    return CommonResponse.error("节点状态为" + processNode.getNodeStatus().getDesc() + "，禁止完成!!!");
                }
                *//* 如果同级和子级都已经完成，直接修改主流程状态为完成 *//*
                // 查询所有CARD类型节点
                Long processId = processNode.getProcessId();
                long totalCount = processNodeService.lambdaQuery()
                        .eq(BProcessNode::getProcessId, processId)
                        .eq(BProcessNode::getGroupType, ProcessNodeGroupTypeEnum.CARD)
                        .count();

                if (totalCount > 0) {
                    long completedCount = processNodeService.lambdaQuery()
                            .eq(BProcessNode::getProcessId, processId)
                            .eq(BProcessNode::getGroupType, ProcessNodeGroupTypeEnum.CARD)
                            .eq(BProcessNode::getNodeStatus, ProcessNodeStatusEnum.COMPLETE)
                            .count();
                    // 因为这里本身是要complete的，所以totalCount-1即可
                    if (completedCount >= (totalCount - 1)) {
                        process.setStatus(ProcessNodeStatusEnum.COMPLETE);
                        processService.updateById(process);
                    }
                }*/
                throw new InvalidParamException("暂不支持此操作");
            case REJECT:
/*                if (isCommon && !ProcessNodeStatusEnum.APPLY.equals(processNode.getNodeStatus())) {
                    return CommonResponse.error("节点状态为" + processNode.getNodeStatus().getDesc() + "，禁止拒绝!!!");
                }
                if (StrUtil.isBlank(dataDTO.getDescription())) {
                    return CommonResponse.error(ErrorResponseEnum.VALIDATE_FAILED, "节点拒绝的理由必须填写");
                }
                processNode.setActualEndTime(null);
                processNode.setActualWorkDuration(0);*/
//                autoNodeStatus = ProcessNodeStatusEnum.START;
                throw new InvalidParamException("暂不支持此操作");
            case DELAY:
                if (StrUtil.isBlank(dataDTO.getDescription())) {
                    return new CommonResponse<>(
                            false,
                            ResponseEnum.FAILED,
                            "节点延迟的理由必须填写",
                            "needToWriteDelayDescription"
                    );
                }
                processNode.setIsDelay(true);
                break;
            case APPLY:
                // 校验
                if(CollectionUtil.isEmpty(dataDTO.getNodeVos())){
                    return CommonResponse.error(ResponseEnum.VALIDATE_FAILED, "节点配置不能为空");
                }
                // 验证节点信息
                EntityValidateUtil.valid(dataDTO.getNodeVos());
                //必须要有工时填报
                int totalWorkTime = workTimeRecordService.lambdaQuery().select(SWorkTimeRecord::getWorkTime)
                        .eq(SWorkTimeRecord::getTypeId, processNode.getId()).list().stream().mapToInt(SWorkTimeRecord::getWorkTime).sum();
                if (totalWorkTime <= 1) {
                    return new CommonResponse<>(
                            false,
                            ResponseEnum.FAILED,
                            "完成节点前必须填写工时!!!",
                            "needToWriteWorkTime"
                    );
                }
                processNode.setActualEndTime(now);
                processNode.setActualWorkDuration(CommonUtil.calcBetweenHour(processNode.getActualStartTime(), processNode.getActualEndTime()));
                LocalDateTime scheduledLastEndTimeDayEnd = processNode.getScheduledLastEndTime().toLocalDate().atTime(LocalTime.MAX);
                if (processNode.getActualEndTime().isAfter(scheduledLastEndTimeDayEnd)) {
                    if (StrUtil.isBlank(dataDTO.getDescription())) {
                        return new CommonResponse<>(
                                false,
                                ResponseEnum.FAILED,
                                "节点延迟的理由必须填写",
                                "needToWriteDelayDescription"
                        );
                    }
                    processNode.setIsDelay(true);
                    processNode.setDelayDescription(dataDTO.getDescription());
                } else {
                    processNode.setDescription(null);
                    processNode.setDelayDescription(StrUtil.EMPTY);
                }
               /* SubmitProcessBO submitProcessBO = new SubmitProcessBO();

                spaceFusionOfficePlatformFeignService.processSubmit(submitProcessBO);*/
                break;
            case UN_START:
                /* 状态清空 */
                processNode.setActualStartTime(null);
                processNode.setActualEndTime(null);
                processNode.setActualWorkDuration(0);
                processNode.setIsDelay(false);
                processNode.setDelayDescription(StrUtil.EMPTY);

                // 如果状态重置的是卡片节点，则流程状态重置为已启动
                if(ProcessNodeGroupTypeEnum.CARD.equals(processNode.getGroupType())){
                    process.setStatus(ProcessNodeStatusEnum.START);
                    processService.updateById(process);
                }
                break;
//            default:
//              return  CommonResponse.error("节点状态为"+processNode.getNodeStatus().getDesc()+"，暂不支持!!!");
        }
        processNode.setDescription(dataDTO.getDescription());
        processNode.setUpdateUserId(curUserId);
        processNode.setUpdateTime(now);
        processNodeLogService.save(processNodeLogService.saveProcessNodeLog(processNode, dataDTO.getNodeStatus().getType().longValue(), ProcessNodeLogTypeEnum.NODE_STATUS));
        processNode.setNodeStatus(dataDTO.getNodeStatus());
        processNodeService.updateById(processNode);

        if(ProcessNodeStatusEnum.APPLY.equals(dataDTO.getNodeStatus())) {
            processNodeService.generateCallBack(processNode, dataDTO.getNodeVos());
        }

//        if(ObjectUtil.isNotNull(autoNodeStatus)){
//            processNode.setDescription("系统自动启动");
//            processNode.setUpdateTime(now.plusSeconds(1));
//            processNodeLogService.save(processNodeLogService.saveProcessNodeLog(processNode,autoNodeStatus.getType().longValue(),ProcessNodeLogTypeEnum.NODE_STATUS));
//            processNode.setNodeStatus(autoNodeStatus);
//            processNodeService.updateById(processNode);
//        }
        return CommonResponse.success(processNode);
    }

    // 审批完成回调
    @PostMapping("/completeCallback")
    @ApiOperation(value = "审批完成回调")
    @SatPermission(apiDesc = "审批完成回调", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> completeCallback(@RequestBody ProcessCallbackBO callbackBO) {
        log.info("流程处理回调(成功) {}", callbackBO);
        String callbackData = callbackBO.getCallbackData();
        ProcessCallbackDTO processCallbackDTO = JacksonUtil.parseObject(callbackData, ProcessCallbackDTO.class);
        if(Objects.isNull(processCallbackDTO)){
            log.error("OA流程回参不能为null");
            return CommonResponse.error("OA流程回参不能为null");
        }
        BProcessNode processNode = processNodeService.getById(callbackBO.getRefId());
        BProcess process = processService.getById(processNode.getProcessId());
        /* 如果同级和子级都已经完成，直接修改主流程状态为完成 */
        // 查询所有CARD类型节点
        Long processId = processNode.getProcessId();
        long totalCount = processNodeService.lambdaQuery()
                .eq(BProcessNode::getProcessId, processId)
                .eq(BProcessNode::getGroupType, ProcessNodeGroupTypeEnum.CARD)
                .count();

        if (totalCount > 0) {
            long completedCount = processNodeService.lambdaQuery()
                    .eq(BProcessNode::getProcessId, processId)
                    .eq(BProcessNode::getGroupType, ProcessNodeGroupTypeEnum.CARD)
                    .eq(BProcessNode::getNodeStatus, ProcessNodeStatusEnum.COMPLETE)
                    .count();
            // 因为这里本身是要complete的，所以totalCount-1即可
            if (completedCount >= (totalCount - 1)) {
                process.setStatus(ProcessNodeStatusEnum.COMPLETE);
                processService.updateById(process);
            }
        }
        processNode.setUpdateTime(LocalDateTime.now());
        processNode.setNodeStatus(ProcessNodeStatusEnum.COMPLETE);
        processNodeService.updateById(processNode);
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            sendCardMessage(processNode, process);
        });
        return CommonResponse.success();
    }

    private void sendCardMessage(BProcessNode processNode, BProcess process) {
        String copySendUserIds = process.getCopySendUserIds();
        List<Long> copySendUserIdList = JacksonUtil.jsonToList(copySendUserIds, Long.class);
        if(CollectionUtil.isEmpty(copySendUserIdList)){
            return;
        }
        try {

            // {节点名称} 已于 {时间}完成，责任人：{姓名}，预计工期：{X天}，实际工期：{X天}。
            String title = "【" + processNode.getName() + "】 已于 "
                    + DateUtil.format(processNode.getUpdateTime(), DatePattern.NORM_DATETIME_PATTERN)
                    + "完成，责任人：" + processNode.getHandleUser()
                    + "，预计工期：" + TimeNumberConverUtil.minutesConvertToDays(processNode.getWorkDuration())
                    + "天，实际工期：" + TimeNumberConverUtil.minutesConvertToDays(processNode.getActualWorkDuration()) + "天。";

            DingCardNotifyBO dingCardNotifyBO =  DingCardNotifyBO.makeNotify(SystemCodeEnum.DIGITAL_BOARD,title, copySendUserIdList,0L, DingCardRedirectEnum.DIGITAL_BOARD);
            rocketMQService.asyncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,dingCardNotifyBO);
        } catch (Exception e) {
            log.error("【{}】 的完成节点审批完成回调调用推送MQ异常", JacksonUtil.toJsonString(copySendUserIdList), e);
            log.error("【{}】 的完成节点审批完成回调调用推送MQ失败", JacksonUtil.toJsonString(copySendUserIdList));
        }
    }

    // 审批拒绝回调
    @PostMapping("/rejectCallback")
    @ApiOperation(value = "审批拒绝回调")
    @SatPermission(apiDesc = "审批拒绝回调", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> rejectCallback(@RequestBody ProcessCallbackBO callbackBO) {
        log.info("流程处理回调(拒绝) {}", callbackBO);
        String callbackData = callbackBO.getCallbackData();
        ProcessCallbackDTO processCallbackDTO = JacksonUtil.parseObject(callbackData, ProcessCallbackDTO.class);
        if(Objects.isNull(processCallbackDTO)){
            log.error("OA流程回参不能为null");
            return CommonResponse.error("OA流程回参不能为null");
        }
        BProcessNode processNode =processNodeService.getById(callbackBO.getRefId());
        processNode.setActualEndTime(null);
        processNode.setActualWorkDuration(0);
        processNode.setUpdateTime(LocalDateTime.now());
        processNode.setNodeStatus(ProcessNodeStatusEnum.REJECT);
        processNodeService.updateById(processNode);
        return CommonResponse.success();
    }

    // 审批取消回调
    @PostMapping("/cancelCallback")
    @ApiOperation(value = "审批取消回调")
    @SatPermission(apiDesc = "审批取消回调", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> cancelCallback(@RequestBody ProcessCallbackBO callbackBO) {
        log.info("流程处理回调(取消) {}", callbackBO);
        String callbackData = callbackBO.getCallbackData();
        ProcessCallbackDTO processCallbackDTO = JacksonUtil.parseObject(callbackData, ProcessCallbackDTO.class);
        if(Objects.isNull(processCallbackDTO)){
            log.error("OA流程回参不能为null");
            return CommonResponse.error("OA流程回参不能为null");
        }
        BProcessNode processNode = processNodeService.getById(callbackBO.getRefId());;

        /* 状态清空 */
        processNode.setActualStartTime(null);
        processNode.setActualEndTime(null);
        processNode.setActualWorkDuration(0);
        processNode.setIsDelay(false);

        // 如果状态重置的是卡片节点，则流程状态重置为已启动
        if(ProcessNodeGroupTypeEnum.CARD.equals(processNode.getGroupType())){
            BProcess process = processService.getById(processNode.getProcessId());
            process.setStatus(ProcessNodeStatusEnum.START);
            processService.updateById(process);
        }
        processNode.setUpdateTime(LocalDateTime.now());
        processNode.setNodeStatus(ProcessNodeStatusEnum.START);
        processNodeService.updateById(processNode);
        return CommonResponse.success();
    }

    @PostMapping("/remove")
    @ApiOperation(value = "删除流程节点")
    @SatPermission(apiDesc = "删除流程节点")
    public CommonResponse<?> remove(@ApiParam(value = "流程节点ID", required = true) @RequestParam("processNodeId") Long processNodeId) {
        BProcessNode curNode = processNodeService.getById(processNodeId), handleNode = curNode;
        if (ObjectUtil.isNull(curNode)) {
            return CommonResponse.error("流程节点ID错误");
        }
        if (ProcessNodeStatusEnum.unEdit(curNode.getNodeStatus())) {
            return CommonResponse.error("该节点已启动，不能直接删除");
        }

        // 主动关联
        List<RNodeJoin> rNodeJoinActiveList = nodeJoinService.lambdaQuery().eq(RNodeJoin::getNodeId, processNodeId).list();
        if (CollectionUtil.isNotEmpty(rNodeJoinActiveList)) {
            boolean anyMatchJoinProcess = rNodeJoinActiveList.stream().anyMatch(rNodeJoin -> rNodeJoin.getJoinType().equals(NodeJoinType.JOIN_PROCESS));
            if (anyMatchJoinProcess) {
                return CommonResponse.error("该节点存在关联流程，不能直接删除，请先解除关联关系");
            }
            boolean anyMatchJoinNode = rNodeJoinActiveList.stream().anyMatch(rNodeJoin -> rNodeJoin.getJoinType().equals(NodeJoinType.JOIN_NODE));
            if (anyMatchJoinNode) {
                return CommonResponse.error("该节点存在关联节点，不能直接删除，请先解除关联关系");
            }
            return CommonResponse.error("该节点存在关联节点，不能直接删除，请先解除关联关系");
        }
        // 被动关联
        List<RNodeJoin> rNodeJoinPassiveList = nodeJoinService.lambdaQuery().eq(RNodeJoin::getTarNodeId, processNodeId).in(RNodeJoin::getJoinType, Arrays.asList(NodeJoinType.JOIN_NODE, NodeJoinType.NODE_JOIN)).list();
        if (CollectionUtil.isNotEmpty(rNodeJoinPassiveList)) {
            boolean anyMatchJoinNode = rNodeJoinPassiveList.stream().anyMatch(rNodeJoin -> rNodeJoin.getJoinType().equals(NodeJoinType.JOIN_NODE));
            if (anyMatchJoinNode) {
                return CommonResponse.error("该节点是被关联流程，不能直接删除1，请先解除关联关系");
            }
            boolean anyMatchNodeJoin= rNodeJoinPassiveList.stream().anyMatch(rNodeJoin -> rNodeJoin.getJoinType().equals(NodeJoinType.NODE_JOIN));
            if (anyMatchNodeJoin) {
                return CommonResponse.error("该节点是被关联节点，不能直接删除2，请先解除关联关系");
            }
            return CommonResponse.error("该节点是被关联节点，不能直接删除3，请先解除关联关系");
        }

        //这里没有直接拿树来做，是为了避免多次查询渲染
        List<BProcessNode> removeList = new ArrayList<>();
        removeList.add(curNode);

        if (ProcessNodeGroupTypeEnum.GROUP.equals(curNode.getGroupType())) {
            // 分组节点需要异常
            List<BProcessNode> removeGroupNodeList = processNodeService.lambdaQuery().eq(BProcessNode::getParentId, curNode.getId()).list();
            if (CollectionUtil.isNotEmpty(removeGroupNodeList) && removeGroupNodeList.size() > 1) {
                return CommonResponse.error("该分钟还存在其他节点，不能直接删除");
            }
            handleNode = removeGroupNodeList.get(0);
            validNodeRemove(handleNode.getId());
            removeList.addAll(removeGroupNodeList);
        } else if (!curNode.isMainNode() && ProcessNodeTypeEnum.MILEPOST.equals(curNode.getNodeType())) {
            long checkCount = processNodeService.lambdaQuery().eq(BProcessNode::getParentId, curNode.getParentId())
                    .eq(BProcessNode::getAccessStatus, CommonUtil.ACCESS_CODE).ne(BProcessNode::getNodeType, ProcessNodeTypeEnum.MILEPOST).count();
            if (checkCount == 1) {
                return CommonResponse.error("该节点在分支，只剩一个有效节点，不能直接删除");
            }
        } else {
            validNodeRemove(processNodeId);
        }
        BProcess process = processService.getById(curNode.getProcessId());
        ProcessTimeVo timeVo = new ProcessTimeVo(process);
        if (!ProcessNodeTypeEnum.MILEPOST.equals(curNode.getNodeType())) {
//            timeVo = ProcessNodeQueueCalc.makeCalcHour(0, curNode).setRemoveId(processNodeId).startCalc();
        }
        boolean hasPreNode = ObjectUtil.isNotNull(curNode.getPreNodeId()), hasNextNode = ObjectUtil.isNotNull(curNode.getNextNodeId());
        boolean isFirstNode = hasNextNode && !hasPreNode, isMidNode = hasNextNode && hasPreNode, isLastNode = !hasNextNode && hasPreNode;
        //--节点连接--
        Map<Long, BProcessNode> processNodeMap = processNodeService.lambdaQuery()
                .eq(isFirstNode, BProcessNode::getId, curNode.getNextNodeId())
                .eq(isLastNode, BProcessNode::getId, curNode.getPreNodeId())
                .in(isMidNode, BProcessNode::getId, Arrays.asList(curNode.getNextNodeId(), curNode.getPreNodeId())).list()
                .stream().collect(Collectors.toMap(BProcessNode::getId, Function.identity()));
        List<BProcessNode> updateList = new ArrayList<>();
        BProcessNode nextNode = null;
        if (isLastNode) {
            BProcessNode preNode = processNodeMap.get(curNode.getPreNodeId());
            preNode.setNextNodeId(null);
            updateList.add(preNode);
        } else {
            nextNode = processNodeMap.get(curNode.getNextNodeId());
            updateList.add(nextNode);
            //首节点删除的处理
            if (isFirstNode) {
                nextNode.setPreNodeId(null);
            }
            if (isMidNode) {
                BProcessNode preNode = processNodeMap.get(curNode.getPreNodeId());
                nextNode.setPreNodeId(curNode.getPreNodeId());
                preNode.setNextNodeId(nextNode.getId());
                updateList.add(preNode);
            }
        }
        List<Long> processNodeIdList = removeList.stream().map(item -> item.getId()).collect(Collectors.toList());
        ProcessNodeQueueTimeCalc queueTimeCalc = ProcessNodeQueueTimeCalc.makeRemoveNode(handleNode, nextNode);
        if (ObjectUtil.isNotNull(queueTimeCalc)) {
            queueTimeCalc.startCalc();
        }
        //为了方便寻找节点，这里等处理完后统一处理
        processNodeService.updateNodeJoinInfo(updateList);
        processNodeService.lambdaUpdate().in(BProcessNode::getId, processNodeIdList).remove();

        removeNodeOtherInfo(processNodeIdList);

        updateProcessStatus(handleNode);
        return CommonResponse.success(timeVo);
    }

    private void removeNodeOtherInfo(List<Long> removeNodeList) {
        CachedThreadPoolSingleton.getInstance().execute(() -> {
            processNodeLogService.lambdaUpdate().in(SProcessNodeLog::getNodeId, removeNodeList).remove();
            //这里还需要判断删除的节点，是否有关联其他的流程或者节点############
        });
    }

    private void updateProcessStatus(BProcessNode processNode){
        // 删除后检查流程状态
        CachedThreadPoolSingleton.getInstance().execute(() -> {
            // 查询所有CARD类型节点
            Long processId = processNode.getProcessId();
            long totalCount = processNodeService.lambdaQuery()
                    .eq(BProcessNode::getProcessId, processId)
                    .eq(BProcessNode::getGroupType, ProcessNodeGroupTypeEnum.CARD)
                    .count();

            if (totalCount > 0) {
                long completedCount = processNodeService.lambdaQuery()
                        .eq(BProcessNode::getProcessId, processId)
                        .eq(BProcessNode::getGroupType, ProcessNodeGroupTypeEnum.CARD)
                        .eq(BProcessNode::getNodeStatus, ProcessNodeStatusEnum.COMPLETE)
                        .count();

                // 当所有卡片节点都完成时更新流程状态
                if (completedCount == totalCount) {
                    processService.lambdaUpdate()
                            .eq(BProcess::getId, processId)
                            .set(BProcess::getStatus, ProcessNodeStatusEnum.COMPLETE)
                            .update();
                }
            }
        });
    }

    @PostMapping("/removeBranch")
    @ApiOperation(value = "删除分支")
    @SatPermission(apiDesc = "删除分支")
    public CommonResponse<?> removeBranch(@Valid @RequestBody RemoveBranchProcessNodeDTO dataDTO) {
        /* 先拿到分支节点ID */
        BProcessNode processNode = processNodeService.lambdaQuery().eq(BProcessNode::getId, dataDTO.getBranchId())
                .eq(BProcessNode::getGroupType, ProcessNodeGroupTypeEnum.BRANCH)
                .isNull(BProcessNode::getParentId).one();
        if (ObjectUtil.isNull(processNode)) {
            return CommonResponse.error("分支节点ID错误");
        }

        ProcessNodeQueueTimeCalc queueTimeCalc = ProcessNodeQueueTimeCalc.makeLinkList(processNode.getProcessId());
        ProcessNodeInfo linkBreachNode = queueTimeCalc.findLinkNode(dataDTO.getBranchId()).getNodeInfo();
        //找到要伤处的分组
        ProcessNodeInfo groupNode = linkBreachNode.getChildNodeLink().findNode(dataDTO.getGroupNodeId());
        if (ObjectUtil.isNull(groupNode)) {
            return CommonResponse.error("分组节点ID错误");
        }
        //因为只有一个有效节点才可以使用这个功能，所以需要判断
        ProcessNodeInfo cardHeadNode = groupNode.getChildNodeLink().getHead();
        if (ObjectUtil.isNotNull(cardHeadNode.getNextNode())) {
            return CommonResponse.error("当前分组不满足移除条件");
        }

        validNodeRemove(cardHeadNode.getNodeId());
        if (cardHeadNode.getProcessNode().getWorkDuration() > 0) {
            //先把分组上面的有效节点重置掉
            ProcessNodeQueueTimeCalc.makeCalcHour(0, cardHeadNode.getProcessNode()).startCalc();
        }

        List<Long> removeList = cardHeadNode.getAllNodeIds();
        //分组删除
        removeList.addAll(groupNode.getAllNodeIds());
        //分支删除
        removeList.add(linkBreachNode.getNodeId());
        //取保留测的分组
        ProcessNodeInfo groupHeadNode = ObjectUtil.isNotNull(groupNode.getPreNode()) ? groupNode.getPreNode() : groupNode.getNextNode();
        BProcessNode grepHeadNodeItem = groupHeadNode.getChildNodeLink().getHead().getProcessNode();
        BProcessNode grepTailNodeItem = groupHeadNode.getChildNodeLink().getTail().getProcessNode();

        //前后节点串联
        grepHeadNodeItem.setPreNodeId(processNode.getPreNodeId());
        grepTailNodeItem.setNextNodeId(processNode.getNextNodeId());
        grepTailNodeItem.setScheduledLastStartTime(grepTailNodeItem.getScheduledStartTime());
        grepTailNodeItem.setScheduledLastEndTime(grepTailNodeItem.getScheduledEndTime());

        List<BProcessNode> nodeList = grepHeadNodeItem.getNodeInfo().getSameLevelNodes();
        if (ObjectUtil.isNotNull(linkBreachNode.getPreNode())) {
            BProcessNode calcNode = linkBreachNode.getPreNode().getProcessNode();
            calcNode.setNextNodeId(grepHeadNodeItem.getId());
            nodeList.add(calcNode);
        }
        if (ObjectUtil.isNotNull(linkBreachNode.getNextNode())) {
            BProcessNode calcNode = linkBreachNode.getNextNode().getProcessNode();
            calcNode.setPreNodeId(grepTailNodeItem.getId());
            nodeList.add(calcNode);
        }
        processNodeService.lambdaUpdate().in(BProcessNode::getId, removeList).remove();
        processNodeService.updateByRemoveBranch(nodeList);
        removeNodeOtherInfo(removeList);
        // 更新流程状态
        updateProcessStatus(processNode);
        return CommonResponse.success();
    }

    private void validNodeRemove(Long nodeId) {
        long count = nodeJoinService.lambdaQuery().eq(RNodeJoin::getTarNodeId, nodeId).count();
        if (count > 0) {
            throw new InvalidParamException("当前节点已被关联，禁止删除");
        }
    }

    @PostMapping("/updateCalcTime")
    @ApiOperation(value = "更新计算时间")
    @SatPermission(apiDesc = "更新计算时间")
    public CommonResponse<ProcessTimeVo> updateCalcTime(@RequestBody @Valid ProcessCalcTimeDTO calcTimeDTO) {
        BProcessNode processNode = processNodeService.getById(calcTimeDTO.getNodeId());
        if (ObjectUtil.isNull(processNode)) {
            return CommonResponse.errorID();
        }
        return CommonResponse.success(ProcessNodeQueueTimeCalc.makeCalcHour(calcTimeDTO.getCalcHour(), processNode).startCalc());
    }


    @PostMapping("/move")
    @ApiOperation(value = "节点移动")
    @SatPermission(apiDesc = "节点移动")
    public CommonResponse<?> move(@RequestBody @Valid ProcessNodeMoveDTO moveDTO) {
        /**
         *  不能移动的情景：
         *   1. 节点被关联了,针对所有节点
         *   2. 节点有关联子节点或者子流程
         *   3. 分组里面如果只剩一个有效节点，哪么这个节点也不能移动
         *  // 里程碑不需要特别处理
         */
        LocalDateTime now = LocalDateTime.now().withNano(0);
        List<BProcessNode> updateNodeList = new ArrayList<>();
        ProcessNodeQueueTimeCalc queueTimeCalc = ProcessNodeQueueTimeCalc.makeLinkList(moveDTO.getProcessId());
        BProcessNode moveNode = queueTimeCalc.findLinkNode(moveDTO.getNodeId());
        if (ObjectUtil.isNull(moveNode)) {
            return CommonResponse.error("可移动节点节点错误。。");
        }
        if (!ProcessNodeTypeEnum.MILEPOST.equals(moveNode.getNodeType())) {
            if (!nodeJoinService.canMoveNode(moveNode.getId())) {
                return CommonResponse.error("当前节点已关联流程/或其他节点，禁止关联");
            }
            if (!moveNode.isMainNode()) {
                long checkCount = processNodeService.lambdaQuery().eq(BProcessNode::getParentId, moveNode.getParentId())
                        .eq(BProcessNode::getAccessStatus, CommonUtil.ACCESS_CODE).ne(BProcessNode::getNodeType, ProcessNodeTypeEnum.MILEPOST).count();
                if (checkCount == 1) {
                    return CommonResponse.error("该节点在分支，只剩一个有效节点，不能直接删除");
                }
            }
        }

        BProcessNode preNode = null;
        if (ObjectUtil.isNotNull(moveDTO.getPreNodeId())) {
            preNode = queueTimeCalc.findLinkNode(moveDTO.getPreNodeId());
            if (ObjectUtil.isNull(preNode)) {
                return CommonResponse.error("前置节点错误。。");
            }
        }
        if (ObjectUtil.isNotNull(moveDTO.getGroupNodeId()) &&
                ObjectUtil.isNull(queueTimeCalc.findLinkNode(moveDTO.getGroupNodeId()))) {
            return CommonResponse.error("错误的分组ID");
        }
        Integer workDuration = moveNode.getWorkDuration();
        boolean isCalcNode = workDuration > 0 && CommonUtil.isAccess(moveNode.getAccessStatus());
        ProcessNodeQueueTimeCalc changeQueueTimeCalc = null;
        if (isCalcNode) {
            changeQueueTimeCalc = ProcessNodeQueueTimeCalc.makeCalcHour(0, moveNode);
            changeQueueTimeCalc.startCalc();
        }

        BProcess process = processService.getById(moveDTO.getProcessId());
        //先找到当前节点的前后置节点
        ProcessNodeInfo movePreNode = moveNode.getNodeInfo().getPreNode(), moveNextNode = moveNode.getNodeInfo().getNextNode();
        //当前节点移走，前后串联
        if (ObjectUtil.isNotNull(movePreNode) && ObjectUtil.isNotNull(moveNextNode)) {
            movePreNode.getProcessNode().setNextNodeId(moveNextNode.getNodeId());
            moveNextNode.getProcessNode().setPreNodeId(movePreNode.getNodeId());
            updateNodeList.add(movePreNode.getProcessNode());
            updateNodeList.add(moveNextNode.getProcessNode());
        } else if (ObjectUtil.isNotNull(movePreNode)) {
            movePreNode.getProcessNode().setNextNodeId(null);
            updateNodeList.add(movePreNode.getProcessNode());
        } else if (ObjectUtil.isNotNull(moveNextNode)) {
            moveNextNode.getProcessNode().setPreNodeId(null);
            updateNodeList.add(moveNextNode.getProcessNode());
        }
        //模板移动的地址不是首节点
        if (ObjectUtil.isNotNull(preNode)) {
            ProcessNodeInfo tarMovePreNode = preNode.getNodeInfo(), tarMoveNextNode = tarMovePreNode.getNextNode();
            //节点移入，前后串联
            tarMovePreNode.getProcessNode().setNextNodeId(moveNode.getId());
            updateNodeList.add(tarMovePreNode.getProcessNode());
            moveNode.setPreNodeId(tarMovePreNode.getNodeId());

            BProcessNode changeNode = tarMovePreNode.checkAndGetPreNode(process.getStartTime());
            if (ObjectUtil.isNotNull(changeQueueTimeCalc) && ObjectUtil.isNotNull(changeNode.getId())) {
                changeNode = changeQueueTimeCalc.findLinkNode(changeNode.getId());
            }
            copyDataTime(moveNode, changeNode, Boolean.TRUE);
            if (ObjectUtil.isNotNull(tarMoveNextNode)) {
                tarMoveNextNode.getProcessNode().setPreNodeId(moveNode.getId());
                moveNode.setNextNodeId(tarMoveNextNode.getNodeId());
                updateNodeList.add(tarMoveNextNode.getProcessNode());
            } else {
                moveNode.setNextNodeId(null);
            }
            moveNode.setParentId(preNode.getParentId());
        } else {
            moveNode.setPreNodeId(null);
            if (ObjectUtil.isNull(moveDTO.getGroupNodeId())) {
                //移动到主分支的头部
                ProcessNodeInfo headInfo = queueTimeCalc.getProcessNodeLink().getHead();
                BProcessNode headNode = queueTimeCalc.getProcessNodeLink().getHead().getProcessNode();
                headNode.setPreNodeId(moveNode.getId());
                moveNode.setNextNodeId(headNode.getId());
                updateNodeList.add(headNode);
                copyDataTime(moveNode, headInfo.checkAndGetHeaderNode(), Boolean.FALSE);
            } else {
                //移动到分组的卡片头部
                BProcessNode moveGroupNode = queueTimeCalc.findLinkNode(moveDTO.getGroupNodeId());
                ProcessNodeInfo headInfo = moveGroupNode.getNodeInfo().getChildNodeLink().getHead();
                BProcessNode headCardNode = headInfo.getProcessNode();
                headCardNode.setPreNodeId(moveNode.getId());
                moveNode.setNextNodeId(headCardNode.getId());
                updateNodeList.add(headCardNode);
                moveNode.setParentId(headCardNode.getParentId());
                copyDataTime(moveNode, headInfo.checkAndGetHeaderNode(), Boolean.FALSE);
            }
        }
        updateNodeList.add(moveNode);
        updateNodeList.forEach(item -> {
            item.setUpdateTime(now);
        });
        processNodeService.updateMoveNodeInfo(updateNodeList);
        if (isCalcNode) {
            ProcessNodeQueueTimeCalc.makeCalcHour(workDuration, moveNode).startCalc();
        }
        return CommonResponse.success();
    }

    private void copyDataTime(BProcessNode srcNode, BProcessNode tarNode, boolean isAfter) {
        if (!ProcessNodeTypeEnum.MILEPOST.equals(srcNode.getNodeType())) {
            if (isAfter) {
                srcNode.setScheduledStartTime(tarNode.getScheduledEndTime());
                srcNode.setScheduledEndTime(tarNode.getScheduledEndTime());
            } else {
                srcNode.setScheduledStartTime(tarNode.getScheduledStartTime());
                srcNode.setScheduledEndTime(tarNode.getScheduledStartTime());
            }
            srcNode.setScheduledLastStartTime(srcNode.getScheduledStartTime());
            srcNode.setScheduledLastEndTime(srcNode.getScheduledEndTime());
            tarNode.setScheduledLastStartTime(tarNode.getScheduledStartTime());
            tarNode.setScheduledLastEndTime(tarNode.getScheduledEndTime());
        }
    }


    @PostMapping("/getNodeLogs")
    @ApiOperation(value = "流程节点日志")
    @SatPermission(apiDesc = "流程节点日志")
    public CommonResponse<List<SProcessNodeLog>> getNodeLogs(@ApiParam(value = "流程节点ID", required = true) @RequestParam("processNodeId") Long processNodeId) {
        List<SProcessNodeLog> processNodeLogList = processNodeLogService.lambdaQuery().eq(SProcessNodeLog::getNodeId, processNodeId).orderByDesc(SProcessNodeLog::getCreateTime).list();
        if (CollectionUtil.isNotEmpty(processNodeLogList)) {
            SProcessNodeLog preNodeLog = null;
            List<SProcessNodeLog> sortLogList = processNodeLogList.stream().sorted(Comparator.comparing(SProcessNodeLog::getCreateTime)).collect(Collectors.toList());
            for (SProcessNodeLog processNodeLog : sortLogList) {
                if (ProcessNodeLogTypeEnum.NODE_STATUS.equals(processNodeLog.getLogType())) {
                    if (ObjectUtil.isNotNull(preNodeLog)) {
                        processNodeLog.setBetweenTime(CommonUtil.betweenTimeDesc(preNodeLog.getCreateTime(), processNodeLog.getCreateTime()));
                    }
                    preNodeLog = processNodeLog;
                } else {
                    //中间状态变更,重置耗时.
                    preNodeLog = null;
                }
            }
        }
        return CommonResponse.success(processNodeLogList);
    }


    /**
     * 根据节点Id获取流程信息
     */
    @PostMapping("/getByNodeProcessInfo")
    @ApiOperation(value = "根据节点Id获取流程信息")
    @SatPermission(apiDesc = "根据节点Id获取流程信息")
    public CommonResponse<BProcess> getByNodeProcessInfo(@Valid @RequestBody QueryByNodeProcessInfoDTO query) {
        Long dataId = query.getDataId();
        BProcessNode processNode = processNodeService.lambdaQuery().select(BProcessNode::getProcessId).eq(BProcessNode::getId, dataId).one();
        if (ObjectUtil.isNull(processNode)) {
            return CommonResponse.errorID();
        }
        BProcess process = processService.lambdaQuery().eq(BProcess::getId, processNode.getProcessId()).one();
        if(Objects.isNull(process)){
            return CommonResponse.errorID();
        }
        return CommonResponse.success(process);
    }

}
