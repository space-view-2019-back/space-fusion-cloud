package com.sf.quality.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import com.sf.api.form.WaveDynamicDataApi;
import com.sf.api.form.WaveProcessApi;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.api.form.WaveDynamicFormMetadataApi;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.sf.form.model.dto.SimpleGetFormInfoListDTO;
import com.sf.form.model.enums.WaveFormDataSourceEnum;
import com.sf.form.model.vo.DynamicInsertDataVo;
import com.sf.form.model.vo.SimpleDynamicFormMetadataVO;
import com.sf.form.model.vo.WaveProcessDataVO;
import com.sf.mq.service.IRocketMQService;
import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.quality.model.dto.planExecution.QueryBWaveProcessPlanExecutionPageDTO;
import com.sf.quality.model.dto.planExecution.QueryProcessPlanExecutionNodeApprovalDTO;
import com.sf.quality.model.dto.planExecution.QueryWaveProcessPlanExecutionNodeDraftDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecuteDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecutionBackToWaitingDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecutionNodeDraftAddDTO;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecutionNodeDraftEditDTO;
import com.sf.quality.model.dto.planExecution.WaveStartPlanNodeFormExecuteDTO;
import com.sf.quality.model.dto.stat.QualityConfirmModelImplementationStatDTO;
import com.sf.quality.model.dto.stat.QualityConfirmModelStatDTO;
import com.sf.quality.model.dto.stat.QualityConfirmOnlineModelStatDTO;
import com.sf.quality.model.dto.stat.QualityConfirmToBeCheckStatDTO;
import com.sf.quality.model.entity.BWaveProcessPlanExecution;
import com.sf.quality.dao.mapper.BWaveProcessPlanExecutionMapper;
import com.sf.quality.model.entity.BWaveProcessPlanExecutionNode;
import com.sf.quality.model.entity.BWaveProcessPlanExecutionNodeDraft;
import com.sf.quality.model.entity.BWaveProcessPlanNode;
import com.sf.quality.model.entity.BWaveProcessPlanVersion;
import com.sf.quality.model.entity.RWaveProcessPlanNodeJoin;
import com.sf.quality.model.enums.ProcessPlanExecutionNodeStatusEnum;
import com.sf.quality.model.enums.ProcessPlanNodeApprovalStatusEnum;
import com.sf.quality.model.enums.ProcessPlanVersionStatus;
import com.sf.quality.model.vo.BWaveProcessPlanExecutionNodeDraftVO;
import com.sf.quality.model.vo.BWaveProcessPlanExecutionPageVO;
import com.sf.quality.model.vo.ProcessPlanExecutionApprovalDetailVO;
import com.sf.quality.model.vo.ProcessPlanExecutionNodeApprovalDetailVO;
import com.sf.quality.model.vo.ProcessPlanExecutionNodeJoinApprovalDetailVO;
import com.sf.quality.model.vo.ProcessPlanVersionVO;
import com.sf.quality.model.vo.stat.QualityConfirmModelImplementationStatOriginDataVO;
import com.sf.quality.model.vo.stat.QualityConfirmModelStatOriginDataVO;
import com.sf.quality.model.vo.stat.QualityConfirmOnlineModelStatVO;
import com.sf.quality.model.vo.stat.QualityConfirmToBeCheckStatOriginDataVO;
import com.sf.quality.service.IBWaveProcessPlanExecutionNodeDraftService;
import com.sf.quality.service.IBWaveProcessPlanExecutionNodeService;
import com.sf.quality.service.IBWaveProcessPlanExecutionService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.quality.service.IBWaveProcessPlanNodeService;
import com.sf.quality.service.IBWaveProcessPlanVersionService;
import com.sf.quality.service.IRWaveProcessPlanNodeJoinService;
import com.sf.quality.service.feign.CodeWaveFormFeignService;
import com.sf.quality.service.feign.SpaceFusionBasicFeignService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * <p>
 * 流程策划执行实例表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-11-04
 */
@Slf4j
@Service
public class BWaveProcessPlanExecutionServiceImpl extends ServiceImpl<BWaveProcessPlanExecutionMapper, BWaveProcessPlanExecution> implements IBWaveProcessPlanExecutionService {

    @Autowired
    private IBWaveProcessPlanVersionService waveProcessPlanVersionService;

    @Autowired
    private IBWaveProcessPlanNodeService waveProcessPlanNodeService;

    @Autowired
    private IRWaveProcessPlanNodeJoinService waveProcessPlanNodeJoinService;

    @Autowired
    private IBWaveProcessPlanExecutionNodeService waveProcessPlanExecutionNodeService;

    @Autowired
    private CodeWaveFormFeignService codeWaveFormFeignService;

    @Autowired
    private IBWaveProcessPlanExecutionNodeDraftService waveProcessPlanExecutionNodeDraftService;

    @Autowired
    private WaveDynamicFormMetadataApi waveDynamicFormMetadataApi;

    @Autowired
    private WaveDynamicDataApi waveDynamicDataApi;

    @Autowired
    private WaveProcessApi waveProcessApi;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IRocketMQService rocketMQService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> planExecute(WaveProcessPlanExecuteDTO dto) {

        ProcessPlanVersionVO latestPublishedVersion = waveProcessPlanVersionService.getLatestPublishedVersion(dto.getProcessPlanDefinitionId());
        if(Objects.isNull(latestPublishedVersion)){
            throw new InvalidParamException("流程策划版本未发布完成或者不存在");
        }

        BWaveProcessPlanVersion waveProcessPlanVersion = waveProcessPlanVersionService.lambdaQuery()
                .eq(BWaveProcessPlanVersion::getId, latestPublishedVersion.getId())
                .eq(BWaveProcessPlanVersion::getStatus, ProcessPlanVersionStatus.PUBLISHED)
                .oneOpt()
                .orElseThrow(() -> new InvalidParamException("流程策划版本未发布或者不存在"));
        List<BWaveProcessPlanNode> waveProcessPlanNodeList = waveProcessPlanNodeService.lambdaQuery()
                .eq(BWaveProcessPlanNode::getProcessPlanVersionId, waveProcessPlanVersion.getId())
                .list();
        if(CollectionUtil.isEmpty(waveProcessPlanNodeList)){
            throw new InvalidParamException("流程策划版本未关联流程节点，当前版本不可用");
        }
        List<RWaveProcessPlanNodeJoin> waveProcessPlanNodeJoinList = waveProcessPlanNodeJoinService.lambdaQuery()
                .eq(RWaveProcessPlanNodeJoin::getProcessPlanVersionId, waveProcessPlanVersion.getId())
                .list();
        if(CollectionUtil.isEmpty(waveProcessPlanNodeJoinList)){
            throw new InvalidParamException("流程策划版本未关联任何表单，当前版本不可用");
        }
        // waveProcessPlanNodeList转成id->实体Map
        Map<Long, BWaveProcessPlanNode> waveProcessPlanNodeIdMap = waveProcessPlanNodeList.stream().collect(Collectors.toMap(BWaveProcessPlanNode::getId, BWaveProcessPlanNode -> BWaveProcessPlanNode));

        // 转成id->实体Map
        Map<Long, RWaveProcessPlanNodeJoin> waveProcessPlanNodeJoinIdMap = waveProcessPlanNodeJoinList.stream().collect(Collectors.toMap(RWaveProcessPlanNodeJoin::getId, RWaveProcessPlanNodeJoin -> RWaveProcessPlanNodeJoin));


        List<Long> formIdList = waveProcessPlanNodeJoinList.stream().map(RWaveProcessPlanNodeJoin::getTargetFormId).collect(Collectors.toList());
        SimpleGetFormInfoListDTO getFormInfoListDTO = new SimpleGetFormInfoListDTO();
        getFormInfoListDTO.setIdList(formIdList);
        getFormInfoListDTO.setNeedAllData(true);
        CommonResponse<List<SimpleDynamicFormMetadataVO>> formInfoListResp = waveDynamicFormMetadataApi.getFormInfoList(getFormInfoListDTO);
        if(!formInfoListResp.isStatus()){
            throw new InvalidParamException("获取表单信息失败");
        }
        List<SimpleDynamicFormMetadataVO> formInfoList = formInfoListResp.getInfo();
        if(CollectionUtil.isEmpty(formInfoList)){
            throw new InvalidParamException("获取表单信息数据失败");
        }
        // 转成id entity Map
        Map<Long, SimpleDynamicFormMetadataVO> formInfoIdMap = formInfoList.stream().collect(Collectors.toMap(SimpleDynamicFormMetadataVO::getId, SimpleDynamicFormMetadataVO -> SimpleDynamicFormMetadataVO));

        BWaveProcessPlanExecution waveProcessPlanExecution = new BWaveProcessPlanExecution();
        waveProcessPlanExecution.setProcessPlanVersionId(waveProcessPlanVersion.getId());
        waveProcessPlanExecution.setExecutionTitle(dto.getExecutionTitle());
        waveProcessPlanExecution.setRemark(dto.getRemark());
        waveProcessPlanExecution.setCreateBy(dto.getLoginId());
        waveProcessPlanExecution.setId(IdUtil.getSnowflakeNextId());
        waveProcessPlanExecution.setProcessPlanDefinitionId(waveProcessPlanVersion.getProcessPlanDefinitionId());

        List<BWaveProcessPlanExecutionNode> waveProcessPlanExecutionNodeList = waveProcessPlanNodeJoinList.stream().map(waveProcessPlanNodeJoin -> {
            BWaveProcessPlanExecutionNode waveProcessPlanExecutionNode = new BWaveProcessPlanExecutionNode();
            waveProcessPlanExecutionNode.setProcessPlanExecutionId(waveProcessPlanExecution.getId());
            waveProcessPlanExecutionNode.setProcessPlanNodeId(waveProcessPlanNodeJoin.getProcessPlanNodeId());
            waveProcessPlanExecutionNode.setProcessPlanNodeJoinId(waveProcessPlanNodeJoin.getId());
            waveProcessPlanExecutionNode.setProcessPlanVersionId(waveProcessPlanNodeJoin.getProcessPlanVersionId());
            waveProcessPlanExecutionNode.setTargetFormId(waveProcessPlanNodeJoin.getTargetFormId());
            waveProcessPlanExecutionNode.setWaveProcessId(null);
            waveProcessPlanExecutionNode.setCreateBy(dto.getLoginId());
            waveProcessPlanExecutionNode.setId(IdUtil.getSnowflakeNextId());
            waveProcessPlanExecutionNode.setStatus(ProcessPlanExecutionNodeStatusEnum.RELEASE_SUCCESS);
            SimpleDynamicFormMetadataVO sfDynamicFormMetadataVO = formInfoIdMap.get(waveProcessPlanNodeJoin.getTargetFormId());
            if(Objects.isNull(sfDynamicFormMetadataVO)){
                throw new InvalidParamException("表单信息不存在,id:" + waveProcessPlanNodeJoin.getTargetFormId());
            }
            if(Integer.valueOf(1).equals(sfDynamicFormMetadataVO.getDelFlag())){
                BWaveProcessPlanNode bWaveProcessPlanNode = waveProcessPlanNodeIdMap.get(waveProcessPlanNodeJoin.getProcessPlanNodeId());
                String nodeName = Objects.nonNull(bWaveProcessPlanNode) ? bWaveProcessPlanNode.getName() : "未知节点";
                throw new InvalidParamException("id："+ waveProcessPlanNodeJoin.getProcessPlanNodeId() +"，节点：["+nodeName+"]关联的表单信息已删除,名称:" + sfDynamicFormMetadataVO.getFormName());
            }
            return waveProcessPlanExecutionNode;
        }).collect(Collectors.toList());

        boolean save = this.save(waveProcessPlanExecution);
        if (!save) {
            throw new InvalidParamException("保存流程执行实例失败");
        }

        boolean saveAll = waveProcessPlanExecutionNodeService.saveBatch(waveProcessPlanExecutionNodeList);
        if (!saveAll) {
            throw new InvalidParamException("保存流程执行节点失败");
        }

        // 异步发送卡片消息
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            // 给每个人发送钉钉卡片
            waveProcessPlanExecutionNodeList.forEach(waveProcessPlanExecutionNode -> {
                RWaveProcessPlanNodeJoin waveProcessPlanNodeJoin = waveProcessPlanNodeJoinIdMap.get(waveProcessPlanExecutionNode.getProcessPlanNodeJoinId());
                String checkRecordUserIds = waveProcessPlanNodeJoin.getCheckRecordUserIds();
                SimpleDynamicFormMetadataVO sfDynamicFormMetadataVO = formInfoIdMap.get(waveProcessPlanNodeJoin.getTargetFormId());
                // 构造钉钉消息内容
                String content = null;
                content = String.format("您有一分表单《%s》需要填写，请及时填写审批。", sfDynamicFormMetadataVO.getFormName());
                // jackson反序列化
                List<Long> checkRecordUserIdList = JacksonUtil.jsonToList(checkRecordUserIds, Long.class);
                sendNotifyCard(waveProcessPlanExecutionNode, content, checkRecordUserIdList);
            });
        });

        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> startPlanNodeFormExecute(WaveStartPlanNodeFormExecuteDTO dto) {
        // 查询节点
        BWaveProcessPlanExecutionNode processPlanExecutionNode = waveProcessPlanExecutionNodeService.lambdaQuery().eq(BWaveProcessPlanExecutionNode::getId, dto.getProcessPlanExecutionNodeId()).one();
        if (Objects.isNull(processPlanExecutionNode)) {
            throw new InvalidParamException("流程策划执行节点不存在");
        }
        if (!Objects.equals(processPlanExecutionNode.getStatus(), ProcessPlanExecutionNodeStatusEnum.RELEASE_SUCCESS)
            && !Objects.equals(processPlanExecutionNode.getStatus(), ProcessPlanExecutionNodeStatusEnum.RETURN_TO_WAIT_TODO)) {
            throw new InvalidParamException("流程执行节点状态异常");
        }
        // 雪花id
        Long customProcessId = IdUtil.getSnowflakeNextId(); // 自定义流程id
        Long customMainId = IdUtil.getSnowflakeNextId();    // 自定义主表id
        processPlanExecutionNode.setStatus(ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS);
        processPlanExecutionNode.setTargetFormDataMainId(customMainId);
        processPlanExecutionNode.setUpdateBy(dto.getLoginId());
        processPlanExecutionNode.setUpdateAt(LocalDateTime.now());
        boolean update = waveProcessPlanExecutionNodeService.updateById(processPlanExecutionNode);
        if (!update) {
            throw new InvalidParamException("更新流程执行节点失败");
        }

        // 查询草稿，如果存在则删除
        BWaveProcessPlanExecutionNodeDraft waveProcessPlanExecutionNodeDraft = waveProcessPlanExecutionNodeDraftService.lambdaQuery()
                .eq(BWaveProcessPlanExecutionNodeDraft::getProcessPlanExecutionNodeId, processPlanExecutionNode.getId())
                .eq(BWaveProcessPlanExecutionNodeDraft::getUserId, dto.getLoginId())
                .one();
        if (Objects.nonNull(waveProcessPlanExecutionNodeDraft)) {
            boolean delete = waveProcessPlanExecutionNodeDraftService.removeById(waveProcessPlanExecutionNodeDraft);
            if (!delete) {
                throw new InvalidParamException("删除流程执行节点草稿失败");
            }
        }

        DynamicDataInsertDTO dynamicDataInsertDTO = dto.getDynamicDataInsertDTO();
        dynamicDataInsertDTO.setCustomProcessId(customProcessId);
        dynamicDataInsertDTO.setCustomMainId(customMainId);
        // 当前是质量确认，设置来源是质量确认
        dynamicDataInsertDTO.setDataSource(WaveFormDataSourceEnum.QUALITY_CONFIRM);
        CommonResponse<DynamicInsertDataVo> insertedDataResp= waveDynamicDataApi.insertDataSysApi(processPlanExecutionNode.getTargetFormId(), dynamicDataInsertDTO);
        if (!insertedDataResp.isStatus()) {
            throw new InvalidParamException("插入表单数据或启动流程失败，原因：" + insertedDataResp.getMsg());
        }
        try {
            DynamicInsertDataVo dynamicInsertDataVo = insertedDataResp.getInfo();
            Boolean whetherStartProcess = dynamicInsertDataVo.getWhetherStartProcess();
            boolean updateProcessInfo = waveProcessPlanExecutionNodeService.lambdaUpdate()
                    .eq(BWaveProcessPlanExecutionNode::getId, dto.getProcessPlanExecutionNodeId())
                    .set(BWaveProcessPlanExecutionNode::getWhetherStartProcess, whetherStartProcess)
                    .set(whetherStartProcess, BWaveProcessPlanExecutionNode::getWaveProcessId, customProcessId)
                    .update();
            if (!updateProcessInfo) {
                log.error("更新流程执行节点失败:processPlanExecutionNodeId:{},mainId:{},waveProcessId:{}", dto.getProcessPlanExecutionNodeId(), customMainId, customProcessId);
            }
        } catch (Exception e) {
            log.error("更新流程执行节点失败exception", e);
            log.error("更新流程执行节点失败exception:processPlanExecutionNodeId:{},mainId:{},waveProcessId:{}", dto.getProcessPlanExecutionNodeId(), customMainId, customProcessId, e);
        }
        return CommonResponse.success();
    }

    /**
     * 发送钉钉考试卡片通知
     * @param userIdList 用户id列表
     * @return 是否成功
     */
    public boolean sendNotifyCard(BWaveProcessPlanExecutionNode waveProcessPlanExecutionNode, String content, List<Long> userIdList) {
        try {
            // 这里假设DingTalkUtil有发送卡片消息的方法，实际可根据你们的实现调整
            // 例如：DingTalkUtil.sendCardMessage(title, content, dingIdList, dingDingExamNotifyId);
            log.info("发送钉钉考试卡片通知 content={}, userIdList={},", content, userIdList);

            DingCardNotifyBO dingCardNotifyBO =  DingCardNotifyBO.makeNotify(SystemCodeEnum.QUALITY_CONFIRM, content, userIdList,waveProcessPlanExecutionNode.getId(), DingCardRedirectEnum.QUALITY_CONFIRM);
            rocketMQService.syncSendOrderly(SfRocketMQGlobalConstant.TOPIC_DING_CARD_MSG,dingCardNotifyBO);
            return true;
        } catch (Exception e) {
            log.error("发送钉钉考试卡片通知失败", e);
            return false;
        }
    }

    @Override
    public ProcessPlanExecutionApprovalDetailVO getProcessPlanExecutionNodeApprovalDetail(QueryProcessPlanExecutionNodeApprovalDTO dto) {
        log.info("获取流程策划执行节点审批状态详情，执行实例ID：{}", dto.getProcessPlanExecutionId());

        // 第一次查询：查询执行实例信息
        BWaveProcessPlanExecution execution = this.getById(dto.getProcessPlanExecutionId());
        if (execution == null) {
            throw new InvalidParamException("流程策划执行实例不存在，ID：" + dto.getProcessPlanExecutionId());
        }

        Long processPlanVersionId = execution.getProcessPlanVersionId();

        // 第二次查询：查询版本信息
        BWaveProcessPlanVersion version = waveProcessPlanVersionService.getById(processPlanVersionId);
        if (version == null) {
            throw new InvalidParamException("流程策划版本不存在，ID：" + processPlanVersionId);
        }

        ProcessPlanExecutionApprovalDetailVO detailVO = new ProcessPlanExecutionApprovalDetailVO();
        // 复制版本基本信息
        BeanUtil.copyProperties(version, detailVO);

        // 第三次查询：查询节点列表（按sequence排序）
        LambdaQueryWrapper<BWaveProcessPlanNode> nodeWrapper = new LambdaQueryWrapper<>();
        nodeWrapper.eq(BWaveProcessPlanNode::getProcessPlanVersionId, processPlanVersionId)
                .orderByAsc(BWaveProcessPlanNode::getSequence);
        List<BWaveProcessPlanNode> nodes = waveProcessPlanNodeService.list(nodeWrapper);

        // 第四次查询：查询节点关联列表
        LambdaQueryWrapper<RWaveProcessPlanNodeJoin> joinWrapper = new LambdaQueryWrapper<>();
        joinWrapper.eq(RWaveProcessPlanNodeJoin::getProcessPlanVersionId, processPlanVersionId);
        List<RWaveProcessPlanNodeJoin> joins = waveProcessPlanNodeJoinService.list(joinWrapper);

        // 第五次查询：查询执行节点列表（用于判断流程是否完成）- 使用执行实例ID查询
        LambdaQueryWrapper<BWaveProcessPlanExecutionNode> executionNodeWrapper = new LambdaQueryWrapper<>();
        executionNodeWrapper.eq(BWaveProcessPlanExecutionNode::getProcessPlanExecutionId, dto.getProcessPlanExecutionId());
        List<BWaveProcessPlanExecutionNode> executionNodes = waveProcessPlanExecutionNodeService.list(executionNodeWrapper);

        // 将执行节点按processPlanNodeId +"_"+ processPlanNodeJoinId,对应唯一的BWaveProcessPlanExecutionNode，用于判断每个关联的form是否已完成流程
        Map<String, BWaveProcessPlanExecutionNode> executionNodeMap = executionNodes.stream().collect(Collectors.toMap(node -> node.getProcessPlanNodeId() + "_" + node.getProcessPlanNodeJoinId(), node -> node));


        // 组装嵌套结构
        // 将节点关联列表按节点ID分组
        Map<Long, List<RWaveProcessPlanNodeJoin>> joinMap = joins.stream()
                .collect(Collectors.groupingBy(RWaveProcessPlanNodeJoin::getProcessPlanNodeId));

        List<Long> waveProcessIdList = executionNodes.stream().map(BWaveProcessPlanExecutionNode::getWaveProcessId).filter(Objects::nonNull).toList();
        CommonResponse<List<WaveProcessDataVO>> queryProcessByIdListResp = waveProcessApi.queryProcessByIdList(waveProcessIdList);
        if (!queryProcessByIdListResp.isStatus()) {
            throw new InvalidParamException("查询流程信息失败，原因：" + queryProcessByIdListResp.getMsg());
        }
        List<WaveProcessDataVO> waveProcessDataVOList = queryProcessByIdListResp.getInfo();
        Map<Long, WaveProcessDataVO> waveProcessDataVOMap = new HashMap<>();
        if(CollectionUtil.isNotEmpty(waveProcessDataVOList)){
            waveProcessDataVOMap.putAll(waveProcessDataVOList.stream().collect(Collectors.toMap(WaveProcessDataVO::getId, waveProcessDataVO -> waveProcessDataVO)));
        }


        // 组装节点详情列表
        List<ProcessPlanExecutionNodeApprovalDetailVO> nodeDetailVOList = nodes.stream()
                .map(node -> {
                    ProcessPlanExecutionNodeApprovalDetailVO nodeDetailVO = new ProcessPlanExecutionNodeApprovalDetailVO();
                    // 复制节点基本信息
                    BeanUtil.copyProperties(node, nodeDetailVO);

                    // 组装节点关联列表
                    List<RWaveProcessPlanNodeJoin> nodeJoins = joinMap.getOrDefault(node.getId(), new ArrayList<>());
                    List<ProcessPlanExecutionNodeJoinApprovalDetailVO> joinDetailVOList = nodeJoins.stream()
                            .map(join -> {
                                ProcessPlanExecutionNodeJoinApprovalDetailVO joinDetailVO = new ProcessPlanExecutionNodeJoinApprovalDetailVO();
                                BeanUtil.copyProperties(join, joinDetailVO);

                                // 查询该关联对应的执行节点
                                BWaveProcessPlanExecutionNode executionNode = executionNodeMap.get(join.getProcessPlanNodeId() + "_" + join.getId());
                                if (Objects.nonNull(executionNode)) {
                                    joinDetailVO.setWaveProcessId(executionNode.getWaveProcessId());
                                    
                                    // 判断是否开启了流程
                                    Boolean whetherStartProcess = executionNode.getWhetherStartProcess();
                                    ProcessPlanExecutionNodeStatusEnum nodeStatus = executionNode.getStatus();
                                    
                                    // 无流程提交：whetherStartProcess为false且status为SUBMIT_SUCCESS
                                    if (Boolean.FALSE.equals(whetherStartProcess) && ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(nodeStatus)) {
                                        // 无流程提交的数据当做已完成
                                        joinDetailVO.setProcessCompleted(true);
                                        joinDetailVO.setProcessStatus(SfProcessStatusEnum.COMPLETED);
                                    } 
                                    // 开启了流程：需要检查流程状态
                                    else if (Boolean.TRUE.equals(whetherStartProcess) && executionNode.getWaveProcessId() != null) {
                                        WaveProcessDataVO waveProcessDataVO = waveProcessDataVOMap.get(executionNode.getWaveProcessId());
                                        if (Objects.isNull(waveProcessDataVO)) {
                                            // 流程数据不存在，认为未开始
                                            joinDetailVO.setProcessCompleted(false);
                                            joinDetailVO.setProcessStatus(SfProcessStatusEnum.UN_START);
                                        } else {
                                            // 根据流程状态判断是否完成
                                            Boolean isCompleted = SfProcessStatusEnum.COMPLETED.equals(waveProcessDataVO.getProcessStatus());
                                            joinDetailVO.setProcessCompleted(isCompleted);
                                            joinDetailVO.setProcessStatus(waveProcessDataVO.getProcessStatus());
                                        }
                                    } 
                                    // 其他情况：未提交或未开始
                                    else {
                                        joinDetailVO.setProcessCompleted(false);
                                        joinDetailVO.setProcessStatus(SfProcessStatusEnum.UN_START);
                                    }
                                } else {
                                    // 如果没有执行节点，说明流程还未启动
                                    joinDetailVO.setWaveProcessId(null);
                                    joinDetailVO.setProcessCompleted(false);
                                    joinDetailVO.setProcessStatus(SfProcessStatusEnum.UN_START);
                                }

                                return joinDetailVO;
                            })
                            .collect(Collectors.toList());
                    nodeDetailVO.setProcessPlanNodeJoinList(joinDetailVOList);

                    // 判断节点审批状态：如果所有关联的form都完成了流程，则节点已审批完
                    boolean allCompleted = joinDetailVOList.stream()
                            .allMatch(join -> Boolean.TRUE.equals(join.getProcessCompleted()));
                    nodeDetailVO.setApprovalStatus(allCompleted 
                            ? ProcessPlanNodeApprovalStatusEnum.COMPLETED
                            : ProcessPlanNodeApprovalStatusEnum.NOT_APPROVED);

                    return nodeDetailVO;
                })
                .collect(Collectors.toList());

        detailVO.setProcessPlanNodeList(nodeDetailVOList);

        return detailVO;
    }

    @Override
    public IPage<BWaveProcessPlanExecutionPageVO> queryProcessPlanExecutionPage(QueryBWaveProcessPlanExecutionPageDTO dto) {
        log.info("分页查询流程策划执行实例列表");
        
        // 先查询分页数据
        IPage<BWaveProcessPlanExecutionPageVO> page = baseMapper.queryProcessPlanExecutionPage(dto);
        
        if (page == null || CollectionUtil.isEmpty(page.getRecords())) {
            return page;
        }
        
        // 获取所有执行实例ID
        List<Long> executionIdList = page.getRecords().stream()
                .map(BWaveProcessPlanExecution::getId)
                .collect(Collectors.toList());
        
        // 查询所有执行节点
        List<BWaveProcessPlanExecutionNode> allExecutionNodes = waveProcessPlanExecutionNodeService.lambdaQuery()
                .in(BWaveProcessPlanExecutionNode::getProcessPlanExecutionId, executionIdList)
                .list();
        
        if (CollectionUtil.isEmpty(allExecutionNodes)) {
            // 如果没有执行节点，所有实例都标记为未审批完
            page.getRecords().forEach(record -> 
                record.setApprovalStatus(ProcessPlanNodeApprovalStatusEnum.NOT_APPROVED)
            );
            return page;
        }
        
        // 按执行实例ID分组
        Map<Long, List<BWaveProcessPlanExecutionNode>> executionNodeMap = allExecutionNodes.stream()
                .collect(Collectors.groupingBy(BWaveProcessPlanExecutionNode::getProcessPlanExecutionId));
        
        // 获取所有需要查询流程状态的流程ID
        List<Long> waveProcessIdList = allExecutionNodes.stream()
                .map(BWaveProcessPlanExecutionNode::getWaveProcessId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        
        // 查询流程状态
        Map<Long, WaveProcessDataVO> waveProcessDataVOMap = new HashMap<>();
        if (CollectionUtil.isNotEmpty(waveProcessIdList)) {
            try {
                CommonResponse<List<WaveProcessDataVO>> queryProcessByIdListResp = waveProcessApi.queryProcessByIdList(waveProcessIdList);
                if (queryProcessByIdListResp.isStatus() && CollectionUtil.isNotEmpty(queryProcessByIdListResp.getInfo())) {
                    waveProcessDataVOMap.putAll(
                        queryProcessByIdListResp.getInfo().stream()
                            .collect(Collectors.toMap(WaveProcessDataVO::getId, vo -> vo))
                    );
                }
            } catch (Exception e) {
                log.error("查询流程状态失败", e);
            }
        }
        
        // 为每个执行实例计算审批状态
        page.getRecords().forEach(record -> {
            List<BWaveProcessPlanExecutionNode> executionNodes = executionNodeMap.get(record.getId());
            
            if (CollectionUtil.isEmpty(executionNodes)) {
                record.setApprovalStatus(ProcessPlanNodeApprovalStatusEnum.NOT_APPROVED);
                return;
            }
            
            // 判断所有节点是否都已完成
            boolean allCompleted = executionNodes.stream().allMatch(node -> {
                // 判断单个节点是否完成
                Boolean whetherStartProcess = node.getWhetherStartProcess();
                ProcessPlanExecutionNodeStatusEnum nodeStatus = node.getStatus();
                
                // 无流程提交：whetherStartProcess为false且status为SUBMIT_SUCCESS
                if (Boolean.FALSE.equals(whetherStartProcess) && ProcessPlanExecutionNodeStatusEnum.SUBMIT_SUCCESS.equals(nodeStatus)) {
                    return true;
                }
                
                // 开启了流程：需要检查流程状态
                if (Boolean.TRUE.equals(whetherStartProcess) && node.getWaveProcessId() != null) {
                    WaveProcessDataVO waveProcessDataVO = waveProcessDataVOMap.get(node.getWaveProcessId());
                    if (waveProcessDataVO != null) {
                        return SfProcessStatusEnum.COMPLETED.equals(waveProcessDataVO.getProcessStatus());
                    }
                }
                
                // 其他情况认为未完成
                return false;
            });
            
            record.setApprovalStatus(allCompleted 
                ? ProcessPlanNodeApprovalStatusEnum.COMPLETED 
                : ProcessPlanNodeApprovalStatusEnum.NOT_APPROVED);
        });
        
        return page;
    }

    public List<QualityConfirmOnlineModelStatVO> onlineModelStat(QualityConfirmOnlineModelStatDTO dto){
        return baseMapper.onlineModelStat(dto);
    }

    public List<QualityConfirmModelStatOriginDataVO> modelStat(QualityConfirmModelStatDTO dto){
        return baseMapper.modelStat(dto);
    }

    public List<QualityConfirmToBeCheckStatOriginDataVO> toBeCheckStat(QualityConfirmToBeCheckStatDTO dto){
        return baseMapper.toBeCheckStat(dto);
    }

    public List<QualityConfirmModelImplementationStatOriginDataVO> modelImplementationStat(QualityConfirmModelImplementationStatDTO dto){
        return baseMapper.modelImplementationStat(dto);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> backToWaiting(WaveProcessPlanExecutionBackToWaitingDTO dto) {
        BWaveProcessPlanExecutionNode waveProcessPlanExecutionNode = waveProcessPlanExecutionNodeService.lambdaQuery()
                .eq(BWaveProcessPlanExecutionNode::getTargetFormId, dto.getFormId())
                .eq(BWaveProcessPlanExecutionNode::getTargetFormDataMainId, dto.getMainDataId())
                .one();
        if(Objects.isNull(waveProcessPlanExecutionNode)){
            throw new InvalidParamException("未找到对应的流程策划执行节点");
        }
        // 查join
        RWaveProcessPlanNodeJoin waveProcessPlanNodeJoin = waveProcessPlanNodeJoinService.lambdaQuery()
                .eq(RWaveProcessPlanNodeJoin::getId, waveProcessPlanExecutionNode.getProcessPlanNodeJoinId())
                .one();
        if(Objects.isNull(waveProcessPlanNodeJoin)){
            throw new InvalidParamException("未找到对应的流程策划执行节点关联");
        }
        SimpleGetFormInfoListDTO getFormInfoListDTO = new SimpleGetFormInfoListDTO();
        getFormInfoListDTO.setIdList(Arrays.asList(waveProcessPlanNodeJoin.getTargetFormId()));
        getFormInfoListDTO.setNeedAllData(true);
        CommonResponse<List<SimpleDynamicFormMetadataVO>> formInfoListResp = waveDynamicFormMetadataApi.getFormInfoList(getFormInfoListDTO);
        if(!formInfoListResp.isStatus()){
            throw new InvalidParamException("获取表单信息失败");
        }
        List<SimpleDynamicFormMetadataVO> formInfoList = formInfoListResp.getInfo();
        if(CollectionUtil.isEmpty(formInfoList)){
            throw new InvalidParamException("获取表单信息数据失败");
        }
        Optional<SimpleDynamicFormMetadataVO> firstFormOpt = formInfoList.stream().findFirst();
        SimpleDynamicFormMetadataVO firstForm = firstFormOpt.orElseThrow(() -> new InvalidParamException("获取表单信息数据失败"));
        boolean update = waveProcessPlanExecutionNodeService.lambdaUpdate()
                .eq(BWaveProcessPlanExecutionNode::getId, waveProcessPlanExecutionNode.getId())
                .set(BWaveProcessPlanExecutionNode::getStatus, ProcessPlanExecutionNodeStatusEnum.RETURN_TO_WAIT_TODO)
                .set(BWaveProcessPlanExecutionNode::getUpdateAt, LocalDateTime.now())
                .set(BWaveProcessPlanExecutionNode::getUpdateBy, dto.getUserId())
                .set(BWaveProcessPlanExecutionNode::getWhetherStartProcess, null)
                .set(BWaveProcessPlanExecutionNode::getWaveProcessId, null)
                .set(BWaveProcessPlanExecutionNode::getTargetFormDataMainId, null)
                .update();
        if(!update){
            throw new InvalidParamException("退回更新数据失败");
        }
        CommonResponse<Boolean> booleanCommonResponse = waveDynamicDataApi.deleteDataSysApi(dto.getFormId(), dto.getMainDataId());
        if(!booleanCommonResponse.isStatus()){
            throw new InvalidParamException("删除低代码数据失败");
        }

        // 异步发送卡片消息
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            // 给每个人发送钉钉卡片
            String checkRecordUserIds = waveProcessPlanNodeJoin.getCheckRecordUserIds();

            // 构造钉钉消息内容
            String content = null;
            content = String.format("您有一分表单《%s》已回退到待办，需要您重新填写填写，请及时填写审批。", firstForm.getFormName());
            // jackson反序列化
            List<Long> checkRecordUserIdList = JacksonUtil.jsonToList(checkRecordUserIds, Long.class);
            sendNotifyCard(waveProcessPlanExecutionNode, content, checkRecordUserIdList);
        });
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<?> addDraft(WaveProcessPlanExecutionNodeDraftAddDTO dto) {
        BWaveProcessPlanExecutionNodeDraft waveProcessPlanExecutionNodeDraft = new BWaveProcessPlanExecutionNodeDraft();
        waveProcessPlanExecutionNodeDraft.setProcessPlanExecutionNodeId(dto.getProcessPlanExecutionNodeId())
                .setUserId(dto.getUserId())
                .setDraftData(dto.getDraftData())
                .setCreateBy(dto.getUserId())
                .setCreateAt(LocalDateTime.now());
        boolean save = waveProcessPlanExecutionNodeDraftService.save(waveProcessPlanExecutionNodeDraft);
        if(!save){
            throw new InvalidParamException("保存草稿失败");
        }
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<?> editDraft(WaveProcessPlanExecutionNodeDraftEditDTO dto) {
        BWaveProcessPlanExecutionNodeDraft waveProcessPlanExecutionNodeDraft = waveProcessPlanExecutionNodeDraftService.lambdaQuery()
                .eq(BWaveProcessPlanExecutionNodeDraft::getId, dto.getId())
                .one();
        if(Objects.isNull(waveProcessPlanExecutionNodeDraft)){
            throw new InvalidParamException("未找到对应的草稿数据");
        }
        // 不是自己的不能修改
        if(!waveProcessPlanExecutionNodeDraft.getUserId().equals(dto.getUserId())){
            throw new InvalidParamException("您没有权限修改该草稿数据");
        }
        boolean update = waveProcessPlanExecutionNodeDraftService.lambdaUpdate()
                .eq(BWaveProcessPlanExecutionNodeDraft::getId, dto.getId())
                .set(BWaveProcessPlanExecutionNodeDraft::getDraftData, dto.getDraftData())
                .set(BWaveProcessPlanExecutionNodeDraft::getUpdateBy, dto.getUserId())
                .set(BWaveProcessPlanExecutionNodeDraft::getUpdateAt, LocalDateTime.now())
                .update();
        if(!update){
            throw new InvalidParamException("修改草稿数据失败");
        }
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<BWaveProcessPlanExecutionNodeDraftVO> queryDraft(QueryWaveProcessPlanExecutionNodeDraftDTO dto) {
        BWaveProcessPlanExecutionNodeDraft waveProcessPlanExecutionNodeDraft = waveProcessPlanExecutionNodeDraftService.lambdaQuery()
                .eq(BWaveProcessPlanExecutionNodeDraft::getProcessPlanExecutionNodeId, dto.getProcessPlanExecutionNodeId())
                .eq(BWaveProcessPlanExecutionNodeDraft::getUserId, dto.getUserId())
                .one();
        if(Objects.isNull(waveProcessPlanExecutionNodeDraft)){
            return CommonResponse.success(null);
        }
        // copy
        BWaveProcessPlanExecutionNodeDraftVO waveProcessPlanExecutionNodeDraftVO = BeanUtil.copyProperties(waveProcessPlanExecutionNodeDraft, BWaveProcessPlanExecutionNodeDraftVO.class);
        return CommonResponse.success(waveProcessPlanExecutionNodeDraftVO);
    }
}
