package com.sf.quality.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.IdUtil;
import com.sf.api.form.DynamicDataApi;
import com.sf.core.constant.SfRocketMQGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.ding.DingCardNotifyBO;
import com.sf.core.model.enums.DingCardRedirectEnum;
import com.sf.core.model.enums.SystemCodeEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.api.form.DynamicFormMetadataApi;
import com.sf.form.model.dto.DynamicDataInsertDTO;
import com.sf.form.model.dto.SimpleGetFormInfoListDTO;
import com.sf.form.model.vo.SimpleDynamicFormMetadataVO;
import com.sf.mq.service.IRocketMQService;
import com.sf.quality.model.dto.planExecution.WaveProcessPlanExecuteDTO;
import com.sf.quality.model.dto.planExecution.WaveStartPlanNodeFormExecuteDTO;
import com.sf.quality.model.entity.BWaveProcessPlanExecution;
import com.sf.quality.dao.mapper.BWaveProcessPlanExecutionMapper;
import com.sf.quality.model.entity.BWaveProcessPlanExecutionNode;
import com.sf.quality.model.entity.BWaveProcessPlanNode;
import com.sf.quality.model.entity.BWaveProcessPlanVersion;
import com.sf.quality.model.entity.RWaveProcessPlanNodeJoin;
import com.sf.quality.model.enums.ProcessPlanExecutionNodeStatusEnum;
import com.sf.quality.model.enums.ProcessPlanVersionStatus;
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
import java.util.List;
import java.util.Map;
import java.util.Objects;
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
    private DynamicFormMetadataApi dynamicFormMetadataApi;

    @Autowired
    private DynamicDataApi dynamicDataApi;

    @Autowired
    private SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private IRocketMQService rocketMQService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> planExecute(WaveProcessPlanExecuteDTO dto) {

        BWaveProcessPlanVersion waveProcessPlanVersion = waveProcessPlanVersionService.lambdaQuery()
                .eq(BWaveProcessPlanVersion::getId, dto.getProcessPlanVersionId())
                .eq(BWaveProcessPlanVersion::getStatus, ProcessPlanVersionStatus.PUBLISHED)
                .oneOpt()
                .orElseThrow(() -> new RuntimeException("流程策划版本未发布或者不存在"));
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
        CommonResponse<List<SimpleDynamicFormMetadataVO>> formInfoListResp = dynamicFormMetadataApi.getFormInfoList(getFormInfoListDTO);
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
                throw new InvalidParamException("节点：["+bWaveProcessPlanNode.getName()+"]关联的表单信息已删除,名称:" + sfDynamicFormMetadataVO.getFormName());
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

        // 给每个人发送钉钉卡片
        waveProcessPlanExecutionNodeList.forEach(waveProcessPlanExecutionNode -> {
            RWaveProcessPlanNodeJoin waveProcessPlanNodeJoin = waveProcessPlanNodeJoinIdMap.get(waveProcessPlanExecutionNode.getProcessPlanNodeJoinId());
            String checkRecordUserIds = waveProcessPlanNodeJoin.getCheckRecordUserIds();
            SimpleDynamicFormMetadataVO sfDynamicFormMetadataVO = formInfoIdMap.get(waveProcessPlanNodeJoin.getTargetFormId());
            // jackson反序列化
            List<Long> checkRecordUserIdList = JacksonUtil.jsonToList(checkRecordUserIds, Long.class);
            sendNotifyCard(waveProcessPlanExecutionNode, sfDynamicFormMetadataVO, checkRecordUserIdList);
        });

        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> startPlanNodeFormExecute(WaveStartPlanNodeFormExecuteDTO dto) {
        // 查询节点
        BWaveProcessPlanExecutionNode processPlanExecutionNode = waveProcessPlanExecutionNodeService.lambdaQuery().eq(BWaveProcessPlanExecutionNode::getProcessPlanExecutionId, dto.getProcessPlanExecutionNodeId()).one();
        if (Objects.isNull(processPlanExecutionNode)) {
            throw new InvalidParamException("流程策划执行节点不存在");
        }
        if (!Objects.equals(processPlanExecutionNode.getStatus(), ProcessPlanExecutionNodeStatusEnum.RELEASE_SUCCESS)) {
            throw new InvalidParamException("流程执行节点状态异常");
        }
        // 雪花id
        processPlanExecutionNode.setWaveProcessId(IdUtil.getSnowflakeNextId());
        processPlanExecutionNode.setStatus(ProcessPlanExecutionNodeStatusEnum.OPEN_PROCESS_SUCCESS);
        processPlanExecutionNode.setUpdateBy(dto.getLoginId());
        processPlanExecutionNode.setUpdateAt(LocalDateTime.now());
        boolean update = waveProcessPlanExecutionNodeService.updateById(processPlanExecutionNode);
        if (!update) {
            throw new InvalidParamException("更新流程执行节点失败");
        }
        DynamicDataInsertDTO dynamicDataInsertDTO = dto.getDynamicDataInsertDTO();
        dynamicDataInsertDTO.setCustomProcessId(processPlanExecutionNode.getWaveProcessId());
        CommonResponse<Long> insertedDataResp= dynamicDataApi.insertDataSysApi(processPlanExecutionNode.getTargetFormId(), dynamicDataInsertDTO);
        if (!insertedDataResp.isStatus()) {
            throw new InvalidParamException("插入表单数据或启动流程失败，原因：" + insertedDataResp.getMsg());
        }
        return CommonResponse.success();
    }

    /**
     * 发送钉钉考试卡片通知
     * @param userIdList 用户id列表
     * @return 是否成功
     */
    public boolean sendNotifyCard(BWaveProcessPlanExecutionNode waveProcessPlanExecutionNode, SimpleDynamicFormMetadataVO sfDynamicFormMetadataVO, List<Long> userIdList) {
        try {
            // 构造钉钉消息内容
            String content = null;
            content = String.format("您有一分表单《%s》需要填写，请及时填写审批。", sfDynamicFormMetadataVO.getFormName());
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
}
