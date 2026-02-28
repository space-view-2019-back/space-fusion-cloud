package com.sf.quality.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sf.api.form.WaveDynamicFormMetadataApi;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.process.SubmitProcessBO;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.model.vo.user.UserBasicInfoVo;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.model.dto.SimpleGetFormInfoListDTO;
import com.sf.form.model.vo.SimpleDynamicFormMetadataVO;
import com.sf.quality.constant.SystemConfigInfo;
import com.sf.quality.dao.mapper.BWaveProcessPlanVersionMapper;
import com.sf.quality.model.dto.processPlan.ProcessPlanNodeJoinSaveDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanNodeSaveDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanQueryDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanVersionCreateDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanVersionStartApprovalDTO;
import com.sf.quality.model.dto.processPlan.ProcessPlanVersionUpdateDTO;
import com.sf.quality.model.dto.remoteProcess.ProcessCallbackDTO;
import com.sf.quality.model.entity.BWaveProcessPlanDefinition;
import com.sf.quality.model.entity.BWaveProcessPlanNode;
import com.sf.quality.model.entity.BWaveProcessPlanNodeJoinDefaultValue;
import com.sf.quality.model.entity.BWaveProcessPlanVersion;
import com.sf.quality.model.entity.RWaveProcessPlanNodeJoin;
import com.sf.quality.model.enums.ProcessPlanVersionStatus;
import com.sf.quality.model.vo.ProcessPlanNodeDetailVO;
import com.sf.quality.model.vo.ProcessPlanNodeJoinDefaultValueDetailVO;
import com.sf.quality.model.vo.ProcessPlanNodeJoinDetailVO;
import com.sf.quality.model.vo.ProcessPlanVersionDetailVO;
import com.sf.quality.model.vo.ProcessPlanVersionVO;
import com.sf.quality.service.IBWaveProcessPlanDefinitionService;
import com.sf.quality.service.IBWaveProcessPlanNodeJoinDefaultValueService;
import com.sf.quality.service.IBWaveProcessPlanNodeService;
import com.sf.quality.service.IBWaveProcessPlanVersionService;
import com.sf.quality.service.IRWaveProcessPlanNodeJoinService;
import com.sf.quality.service.feign.CodeWaveFormFeignService;
import com.sf.quality.service.feign.SpaceFusionBasicFeignService;
import com.sf.quality.service.feign.SpaceFusionOfficePlatformFeignService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * <p>
 * 流程策划版本服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-10-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BWaveProcessPlanVersionServiceImpl extends ServiceImpl<BWaveProcessPlanVersionMapper, BWaveProcessPlanVersion> implements IBWaveProcessPlanVersionService {

    private final IBWaveProcessPlanDefinitionService processPlanDefinitionService;
    private final IBWaveProcessPlanNodeService waveProcessPlanNodeService;
    private final IRWaveProcessPlanNodeJoinService waveProcessPlanNodeJoinService;
    private final IBWaveProcessPlanNodeJoinDefaultValueService waveProcessPlanNodeJoinDefaultValueService;
    private final SpaceFusionOfficePlatformFeignService spaceFusionOfficePlatformFeignService;
    private final SpaceFusionBasicFeignService spaceFusionBasicFeignService;

    @Autowired
    private CodeWaveFormFeignService codeWaveFormFeignService;

    @Autowired
    private WaveDynamicFormMetadataApi waveDynamicFormMetadataApi;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProcessPlanVersion(ProcessPlanVersionCreateDTO createDTO) {
        log.info("创建流程策划版本，流程策划定义ID：{}", createDTO.getProcessPlanDefinitionId());

        // 检查流程策划定义是否存在
        BWaveProcessPlanDefinition processPlanDefinition = processPlanDefinitionService.getById(createDTO.getProcessPlanDefinitionId());
        if (processPlanDefinition == null) {
            throw new InvalidParamException("流程策划定义不存在，ID：" + createDTO.getProcessPlanDefinitionId());
        }

        // 如果流程版本中存在未发布（非PUBLISHED）的最新版本，则不允许继续创建新的设计中版本
        boolean hadDesigningVersion = this.lambdaQuery()
                .eq(BWaveProcessPlanVersion::getProcessPlanDefinitionId, processPlanDefinition.getId())
                .eq(BWaveProcessPlanVersion::getIsLatest, true)
                .ne(BWaveProcessPlanVersion::getStatus, ProcessPlanVersionStatus.PUBLISHED).count() > 0;
        if (hadDesigningVersion) {
            throw new InvalidParamException("当前流程策划有未发布的版本，请先处理完成后再创建新版本！");
        }

        // 获取下一个版本号
        Integer nextVersion = baseMapper.getNextVersionNumber(createDTO.getProcessPlanDefinitionId());

        // 生成版本名称
        String versionName = "流程策划版本V" + nextVersion;

        // 创建流程策划版本
        BWaveProcessPlanVersion processPlanVersion = new BWaveProcessPlanVersion();
        processPlanVersion.setProcessPlanDefinitionId(createDTO.getProcessPlanDefinitionId());
        processPlanVersion.setVersion(nextVersion);
        processPlanVersion.setVersionName(versionName);
        processPlanVersion.setStatus(ProcessPlanVersionStatus.DRAFT);
        processPlanVersion.setIsLatest(true);
        processPlanVersion.setCreateBy(SpaceFusionStpUtil.getLoginId());
        processPlanVersion.setCreateAt(LocalDateTime.now());
        processPlanVersion.setUpdateAt(LocalDateTime.now());
        processPlanVersion.setUpdateBy(SpaceFusionStpUtil.getLoginId());

        // 校验表单
        checkFormExist(createDTO.getProcessPlanNodeList());

        // 保存版本
        boolean result = this.save(processPlanVersion);
        if (!result) {
            throw new InvalidParamException("创建流程策划版本失败");
        }

        // 更新其他版本为非最新版本
        baseMapper.updateOtherVersionsToNotLatest(createDTO.getProcessPlanDefinitionId(), processPlanVersion.getId());

        // 保存版本关联的节点和关联关系
        saveVersionNodesAndJoins(processPlanVersion.getId(), createDTO.getProcessPlanNodeList());

        log.info("流程策划版本创建成功，版本ID：{}，版本号：{}", processPlanVersion.getId(), nextVersion);
        return processPlanVersion.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateProcessPlanVersion(ProcessPlanVersionUpdateDTO updateDTO) {
        log.info("更新流程策划版本，版本ID：{}", updateDTO.getVersionId());

        // 检查版本是否存在且为草稿状态
        BWaveProcessPlanVersion existingVersion = this.getById(updateDTO.getVersionId());
        if (existingVersion == null) {
            throw new InvalidParamException("流程策划版本不存在，ID：" + updateDTO.getVersionId());
        }

        if (existingVersion.getStatus() == ProcessPlanVersionStatus.PUBLISHED) {
            throw new InvalidParamException("已发布的版本不允许修改");
        }

        // 校验表单
        checkFormExist(updateDTO.getProcessPlanNodeList());

        // 更新版本更新时间
        existingVersion.setUpdateAt(LocalDateTime.now());
        existingVersion.setUpdateBy(SpaceFusionStpUtil.getLoginId());
        this.updateById(existingVersion);

        // 删除旧节点和关联
        deleteVersionNodesAndJoins(updateDTO.getVersionId());

        // 保存新节点和关联
        saveVersionNodesAndJoins(updateDTO.getVersionId(), updateDTO.getProcessPlanNodeList());

        log.info("流程策划版本更新成功，版本ID：{}", updateDTO.getVersionId());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> publishProcessPlanVersionCallback(ProcessCallbackDTO dto, ProcessPlanVersionStatus status) {
        Long versionId = dto.getProcessPlanVersionId();
        log.info("回调发布流程策划版本，版本ID：{}", versionId);
        log.info("回调发布流程策划版本，版本dto：{}", dto);
        log.info("回调发布流程策划版本，版本status：{}", status);
        // 检查版本是否存在
        BWaveProcessPlanVersion processPlanVersion = this.getById(versionId);
        if (processPlanVersion == null) {
            throw new InvalidParamException("回调流程策划版本不存在，ID：" + versionId);
        }

        if (processPlanVersion.getStatus() == ProcessPlanVersionStatus.PUBLISHED) {
            throw new InvalidParamException("回调该版本已发布");
        }

        // 更新版本为已发布状态
        LambdaUpdateWrapper<BWaveProcessPlanVersion> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(BWaveProcessPlanVersion::getId, versionId)
                .set(BWaveProcessPlanVersion::getStatus, status)
                .set(BWaveProcessPlanVersion::getUpdateAt, LocalDateTime.now())
                .set(BWaveProcessPlanVersion::getUpdateBy, SpaceFusionStpUtil.getLoginId());

        boolean result = this.update(updateWrapper);
        if (!result) {
            throw new InvalidParamException("回调发布流程策划版本失败");
        }

        log.info("回调发布流程策划版本成功，版本ID：{}", versionId);
        return CommonResponse.success();
    }

    @Override
    public IPage<ProcessPlanVersionVO> queryProcessPlanVersions(ProcessPlanQueryDTO queryDTO) {
        Page<ProcessPlanVersionVO> page = new Page<>(queryDTO.getCurrent(), queryDTO.getSize());
        return baseMapper.queryProcessPlanVersions(page, queryDTO);
    }

    @Override
    public ProcessPlanVersionVO getProcessPlanVersionDetail(Long versionId) {
        return baseMapper.getProcessPlanVersionDetail(versionId);
    }

    @Override
    public ProcessPlanVersionDetailVO getProcessPlanVersionDetailWithNodes(Long versionId) {
        log.info("获取流程策划版本详情（包含节点和关联信息），版本ID：{}", versionId);

        // 第一次查询：查询版本信息
        BWaveProcessPlanVersion version = this.getById(versionId);
        if (version == null) {
            throw new InvalidParamException("流程策划版本不存在，ID：" + versionId);
        }

        ProcessPlanVersionDetailVO detailVO = new ProcessPlanVersionDetailVO();
        // 复制版本基本信息
        BeanUtil.copyProperties(version, detailVO);

        // 第二次查询：查询节点列表（按sequence排序）
        LambdaQueryWrapper<BWaveProcessPlanNode> nodeWrapper = new LambdaQueryWrapper<>();
        nodeWrapper.eq(BWaveProcessPlanNode::getProcessPlanVersionId, versionId)
                .orderByAsc(BWaveProcessPlanNode::getSequence);
        List<BWaveProcessPlanNode> nodes = waveProcessPlanNodeService.list(nodeWrapper);

        // 第三次查询：查询节点关联列表
        LambdaQueryWrapper<RWaveProcessPlanNodeJoin> joinWrapper = new LambdaQueryWrapper<>();
        joinWrapper.eq(RWaveProcessPlanNodeJoin::getProcessPlanVersionId, versionId);
        List<RWaveProcessPlanNodeJoin> joins = waveProcessPlanNodeJoinService.list(joinWrapper);

        // 第四次查询：查询所有默认值配置
        List<BWaveProcessPlanNodeJoinDefaultValue> defaultValues = waveProcessPlanNodeJoinDefaultValueService.getByVersionId(versionId);

        // 组装嵌套结构
        // 将节点关联列表按节点ID分组
        Map<Long, List<RWaveProcessPlanNodeJoin>> joinMap = joins.stream()
                .collect(Collectors.groupingBy(RWaveProcessPlanNodeJoin::getProcessPlanNodeId));

        // 将默认值列表按nodeJoinId分组
        Map<Long, List<BWaveProcessPlanNodeJoinDefaultValue>> defaultValueMap = defaultValues.stream()
                .collect(Collectors.groupingBy(BWaveProcessPlanNodeJoinDefaultValue::getProcessPlanNodeJoinId));

        // 组装节点详情列表
        List<ProcessPlanNodeDetailVO> nodeDetailVOList = nodes.stream()
                .map(node -> {
                    ProcessPlanNodeDetailVO nodeDetailVO = new ProcessPlanNodeDetailVO();
                    // 复制节点基本信息
                    BeanUtil.copyProperties(node, nodeDetailVO);

                    // 组装节点关联列表
                    List<RWaveProcessPlanNodeJoin> nodeJoins = joinMap.getOrDefault(node.getId(), new ArrayList<>());
                    List<ProcessPlanNodeJoinDetailVO> joinDetailVOList = nodeJoins.stream()
                            .map(join -> {
                                ProcessPlanNodeJoinDetailVO joinDetailVO = new ProcessPlanNodeJoinDetailVO();
                                BeanUtil.copyProperties(join, joinDetailVO);

                                // 组装默认值列表
                                List<BWaveProcessPlanNodeJoinDefaultValue> joinDefaultValues = 
                                        defaultValueMap.getOrDefault(join.getId(), new ArrayList<>());
                                List<ProcessPlanNodeJoinDefaultValueDetailVO> defaultValueVOList = joinDefaultValues.stream()
                                        .map(defaultValue -> {
                                            ProcessPlanNodeJoinDefaultValueDetailVO defaultValueVO = new ProcessPlanNodeJoinDefaultValueDetailVO();
                                            BeanUtil.copyProperties(defaultValue, defaultValueVO);
                                            return defaultValueVO;
                                        })
                                        .collect(Collectors.toList());
                                joinDetailVO.setDefaultValueList(defaultValueVOList);

                                return joinDetailVO;
                            })
                            .collect(Collectors.toList());
                    nodeDetailVO.setProcessPlanNodeJoinList(joinDetailVOList);

                    return nodeDetailVO;
                })
                .collect(Collectors.toList());

        detailVO.setProcessPlanNodeList(nodeDetailVOList);

        return detailVO;
    }

    @Override
    public List<ProcessPlanVersionVO> getVersionsByProcessPlanDefinitionId(Long processPlanDefinitionId) {
        return baseMapper.getVersionsByProcessPlanDefinitionId(processPlanDefinitionId);
    }

    @Override
    public ProcessPlanVersionVO getLatestVersion(Long processPlanDefinitionId) {
        return baseMapper.getLatestVersion(processPlanDefinitionId);
    }

    @Override
    public ProcessPlanVersionVO getLatestPublishedVersion(Long processPlanDefinitionId) {
        return baseMapper.getLatestPublishedVersion(processPlanDefinitionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteProcessPlanVersion(Long versionId) {
        log.info("删除流程策划版本，版本ID：{}", versionId);

        // 检查版本是否存在且为草稿状态
        BWaveProcessPlanVersion processPlanVersion = this.getById(versionId);
        if (processPlanVersion == null) {
            throw new InvalidParamException("流程策划版本不存在，ID：" + versionId);
        }

        if (processPlanVersion.getStatus() == ProcessPlanVersionStatus.PUBLISHED) {
            throw new InvalidParamException("已发布的版本不允许删除");
        }

        if (processPlanVersion.getStatus() == ProcessPlanVersionStatus.APPROVING) {
            throw new InvalidParamException("审批中的版本不允许删除");
        }

        // 删除版本关联的节点和关联关系
        deleteVersionNodesAndJoins(versionId);

        // 删除版本
        boolean result = this.removeById(versionId);
        if (!result) {
            throw new InvalidParamException("删除流程策划版本失败");
        }

        log.info("流程策划版本删除成功，版本ID：{}", versionId);
        return true;
    }

    @Override
    public CommonResponse<?> startApproval(ProcessPlanVersionStartApprovalDTO dto) {
        Long versionId = dto.getVersionId();
        // 检查版本是否存在
        BWaveProcessPlanVersion processPlanVersion = this.getById(versionId);
        if (processPlanVersion == null) {
            throw new InvalidParamException("流程策划版本不存在，ID：" + versionId);
        }

        if (processPlanVersion.getStatus() == ProcessPlanVersionStatus.PUBLISHED) {
            throw new InvalidParamException("该版本已发布");
        }

        // 查询定义
        BWaveProcessPlanDefinition processPlanDefinition = processPlanDefinitionService.getById(processPlanVersion.getProcessPlanDefinitionId());
        if (processPlanDefinition == null) {
            throw new InvalidParamException("流程策划定义不存在，ID：" + processPlanVersion.getProcessPlanDefinitionId());
        }

        // 更新版本为审批中
        LambdaUpdateWrapper<BWaveProcessPlanVersion> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(BWaveProcessPlanVersion::getId, versionId)
                .set(BWaveProcessPlanVersion::getStatus, ProcessPlanVersionStatus.APPROVING)
                .set(BWaveProcessPlanVersion::getUpdateAt, LocalDateTime.now())
                .set(BWaveProcessPlanVersion::getUpdateBy, SpaceFusionStpUtil.getLoginId());

        boolean result = this.update(updateWrapper);
        if (!result) {
            throw new InvalidParamException("更新流程策划版本状态失败");
        }
        // 发起远程流程
        generateCallBack(processPlanDefinition, processPlanVersion, dto.getNodeVos());
        return CommonResponse.success();
    }

    /**
     * 保存版本关联的节点和关联关系
     */
    private void saveVersionNodesAndJoins(Long processPlanVersionId, List<ProcessPlanNodeSaveDTO> processPlanNodeList) {
        List<ProcessPlanNodeSaveDTO> sortedNodes = processPlanNodeList.stream()
                .sorted((o1, o2) -> Integer.compare(o1.getSequence(), o2.getSequence()))
                .collect(Collectors.toList());

        List<BWaveProcessPlanNode> waveProcessPlanNodeSaveList = new ArrayList<>();
        List<RWaveProcessPlanNodeJoin> waveProcessPlanNodeJoinSaveList = new ArrayList<>();
        List<BWaveProcessPlanNodeJoinDefaultValue> waveProcessPlanNodeJoinDefaultValueSaveList = new ArrayList<>();

        // 校验sequence是否连续和组装数据
        for (int i = 0; i < sortedNodes.size(); i++) {
            ProcessPlanNodeSaveDTO processPlanNodeSaveDTO = sortedNodes.get(i);
            if (processPlanNodeSaveDTO.getSequence() != i + 1) {
                throw new InvalidParamException("流程节点顺序不连续");
            }

            BWaveProcessPlanNode waveProcessPlanNode = new BWaveProcessPlanNode();
            waveProcessPlanNode.setId(IdUtil.getSnowflakeNextId());
            waveProcessPlanNode.setProcessPlanVersionId(processPlanVersionId);
            waveProcessPlanNode.setSequence(processPlanNodeSaveDTO.getSequence());
            waveProcessPlanNode.setCode(processPlanNodeSaveDTO.getCode());
            waveProcessPlanNode.setName(processPlanNodeSaveDTO.getName());
            waveProcessPlanNode.setCreateBy(SpaceFusionStpUtil.getLoginId());
            waveProcessPlanNode.setCreateAt(LocalDateTime.now());
            waveProcessPlanNodeSaveList.add(waveProcessPlanNode);

            List<RWaveProcessPlanNodeJoin> waveProcessPlanNodeJoinList = processPlanNodeSaveDTO.getProcessPlanNodeJoinList().stream()
                    .map(processPlanNodeJoinSaveDTO -> {
                        RWaveProcessPlanNodeJoin waveProcessPlanNodeJoin = new RWaveProcessPlanNodeJoin();
                        waveProcessPlanNodeJoin.setId(IdUtil.getSnowflakeNextId());
                        waveProcessPlanNodeJoin.setProcessPlanVersionId(processPlanVersionId);
                        waveProcessPlanNodeJoin.setProcessPlanNodeId(waveProcessPlanNode.getId());
                        waveProcessPlanNodeJoin.setTargetFormId(processPlanNodeJoinSaveDTO.getTargetFormId());
                        waveProcessPlanNodeJoin.setCreateBy(SpaceFusionStpUtil.getLoginId());
                        waveProcessPlanNodeJoin.setCreateAt(LocalDateTime.now());
                        // 组装数据
                        processPlanNodeJoinSaveDTO.makeData();
                        waveProcessPlanNodeJoin.setCheckRecordUserIds(processPlanNodeJoinSaveDTO.getCheckRecordUserIds());
                        waveProcessPlanNodeJoin.setReviewUserIds(processPlanNodeJoinSaveDTO.getReviewUserIds());
                        waveProcessPlanNodeJoin.setApproveUserIds(processPlanNodeJoinSaveDTO.getApproveUserIds());

                        // 组装默认值列表
                        if (CollectionUtil.isNotEmpty(processPlanNodeJoinSaveDTO.getDefaultValueList())) {
                            List<BWaveProcessPlanNodeJoinDefaultValue> defaultValues = processPlanNodeJoinSaveDTO.getDefaultValueList().stream()
                                    .map(defaultValueDTO -> {
                                        BWaveProcessPlanNodeJoinDefaultValue defaultValue = new BWaveProcessPlanNodeJoinDefaultValue();
                                        defaultValue.setId(IdUtil.getSnowflakeNextId());
                                        defaultValue.setProcessPlanVersionId(processPlanVersionId);
                                        defaultValue.setProcessPlanNodeId(waveProcessPlanNode.getId());
                                        defaultValue.setProcessPlanNodeJoinId(waveProcessPlanNodeJoin.getId());
                                        defaultValue.setFieldName(defaultValueDTO.getFieldName());
                                        defaultValue.setDefaultValue(defaultValueDTO.getDefaultValue());
                                        defaultValue.setCreateBy(SpaceFusionStpUtil.getLoginId());
                                        defaultValue.setCreateAt(LocalDateTime.now());
                                        return defaultValue;
                                    }).collect(Collectors.toList());
                            waveProcessPlanNodeJoinDefaultValueSaveList.addAll(defaultValues);
                        }

                        return waveProcessPlanNodeJoin;
                    }).collect(Collectors.toList());
            waveProcessPlanNodeJoinSaveList.addAll(waveProcessPlanNodeJoinList);
        }

        // 组装nextNodeId
        for (int i = 0; i < waveProcessPlanNodeSaveList.size(); i++) {
            BWaveProcessPlanNode waveProcessPlanNode = waveProcessPlanNodeSaveList.get(i);
            if (i < waveProcessPlanNodeSaveList.size() - 1) {
                waveProcessPlanNode.setNextNodeId(waveProcessPlanNodeSaveList.get(i + 1).getId());
            } else {
                waveProcessPlanNode.setNextNodeId(null);
            }
        }

        // 批量保存
        boolean saveWaveProcessPlanNodeResult = waveProcessPlanNodeService.saveBatch(waveProcessPlanNodeSaveList);
        if (!saveWaveProcessPlanNodeResult) {
            throw new InvalidParamException("保存流程策划节点失败");
        }
        boolean saveWaveProcessPlanNodeJoinResult = waveProcessPlanNodeJoinService.saveBatch(waveProcessPlanNodeJoinSaveList);
        if (!saveWaveProcessPlanNodeJoinResult) {
            throw new InvalidParamException("保存流程策划节点关联流程失败");
        }

        // 保存默认值配置
        if (CollectionUtil.isNotEmpty(waveProcessPlanNodeJoinDefaultValueSaveList)) {
            boolean saveDefaultValueResult = waveProcessPlanNodeJoinDefaultValueService.saveBatch(waveProcessPlanNodeJoinDefaultValueSaveList);
            if (!saveDefaultValueResult) {
                throw new InvalidParamException("保存流程策划节点关联默认值配置失败");
            }
        }
    }

    /**
     * 删除版本关联的节点和关联关系
     */
    private void deleteVersionNodesAndJoins(Long processPlanVersionId) {
        // 先删除默认值配置
        waveProcessPlanNodeJoinDefaultValueService.deleteByVersionId(processPlanVersionId);

        // 再删除关联
        LambdaQueryWrapper<RWaveProcessPlanNodeJoin> joinWrapper = new LambdaQueryWrapper<>();
        joinWrapper.eq(RWaveProcessPlanNodeJoin::getProcessPlanVersionId, processPlanVersionId);
        boolean removeNodeJoin = waveProcessPlanNodeJoinService.remove(joinWrapper);
        if (!removeNodeJoin) {
            log.warn("删除流程策划节点关联数据为空，版本ID：{}", processPlanVersionId);
            throw new InvalidParamException("处理流程策划节点关联数据失败");
        }

        // 最后删除节点
        LambdaQueryWrapper<BWaveProcessPlanNode> nodeWrapper = new LambdaQueryWrapper<>();
        nodeWrapper.eq(BWaveProcessPlanNode::getProcessPlanVersionId, processPlanVersionId);
        boolean removePlanNode = waveProcessPlanNodeService.remove(nodeWrapper);
        if (!removePlanNode) {
            log.warn("删除流程策划节点数据为空，版本ID：{}", processPlanVersionId);
            throw new InvalidParamException("处理流程策划节点数据失败");
        }
    }

    public void generateCallBack(BWaveProcessPlanDefinition processPlanDefinition, BWaveProcessPlanVersion processPlanVersion, List<SfProcessNodeVo> nodeVos) {
        Integer TEMPLATE_GROUP_TYPE = 6;
        SubmitProcessBO submitProcessBO = new SubmitProcessBO(TEMPLATE_GROUP_TYPE, 1, nodeVos);
        Map<String, String> cardInfoMap = getCardMap(processPlanDefinition, processPlanVersion);

        submitProcessBO.setDataId(processPlanVersion.getId());

        ProcessPlanVersionDetailVO detail = getProcessPlanVersionDetailWithNodes(processPlanVersion.getId());

        // 详情内容放进去
        submitProcessBO.setCacheData(JacksonUtil.toJsonString(detail));
        submitProcessBO.setCardInfoMap(cardInfoMap);
        submitProcessBO.setSuccessCallbackUrl(SystemConfigInfo.instance.getApplicationName() + "/wave-process-plan-version/publishApplyCallBackComplete");
        submitProcessBO.setFailCallbackUrl(SystemConfigInfo.instance.getApplicationName() + "/wave-process-plan-version/publishApplyCallBackReject");
        submitProcessBO.setCancelCallbackUrl(SystemConfigInfo.instance.getApplicationName() + "/wave-process-plan-version/publishApplyCallBackCancel");
        ProcessCallbackDTO processCallbackDTO = new ProcessCallbackDTO();
        processCallbackDTO.setProcessPlanVersionId(processPlanVersion.getId());
        submitProcessBO.setCallbackData(JacksonUtil.toJsonString(processCallbackDTO));

        // 校对
        Optional<SfProcessNodeVo> submitNode = nodeVos.stream().filter(item -> Integer.valueOf(1).equals(item.getSequence())).findFirst();
        List<UserBasicInfoVo> submitNodeHandleInfos = submitNode.get().getHandleInfos();
        UserBasicInfoVo submitNodeFirstUser = submitNodeHandleInfos.getFirst();
        submitProcessBO.setLoginId(submitNodeFirstUser.getId());


        // 审批
        Optional<SfProcessNodeVo> applyNode = nodeVos.stream().filter(item -> Integer.valueOf(2).equals(item.getSequence())).findFirst();
        List<UserBasicInfoVo> applyNodeHandleInfos = applyNode.get().getHandleInfos();
        List<Long> applyNodeHandleInfosUserIdList = applyNodeHandleInfos.stream().map(applyNodeHandleInfo -> applyNodeHandleInfo.getId()).toList();
        Map<String, List<Long>> applyKeyUserMaps = new HashMap<>();
        applyKeyUserMaps.put("wave_process_plan_apply", applyNodeHandleInfosUserIdList);

        // 会签
        Optional<SfProcessNodeVo> applyNodeAnd = nodeVos.stream().filter(item -> Integer.valueOf(3).equals(item.getSequence())).findFirst();
        List<UserBasicInfoVo> applyNodeHandleInfosAnd = applyNodeAnd.get().getHandleInfos();
        List<Long> applyNodeHandleInfosAndUserIdList = applyNodeHandleInfosAnd.stream().map(applyNodeHandleInfo -> applyNodeHandleInfo.getId()).toList();
        applyKeyUserMaps.put("wave_process_plan_apply_and", applyNodeHandleInfosAndUserIdList);



        // 批准
        Optional<SfProcessNodeVo> applyNodeApprove = nodeVos.stream().filter(item -> Integer.valueOf(4).equals(item.getSequence())).findFirst();
        List<UserBasicInfoVo> applyNodeHandleInfosApprove = applyNodeApprove.get().getHandleInfos();
        List<Long> applyNodeHandleInfosApproveUserIdList = applyNodeHandleInfosApprove.stream().map(applyNodeHandleInfo -> applyNodeHandleInfo.getId()).toList();
        applyKeyUserMaps.put("wave_process_plan_approve", applyNodeHandleInfosApproveUserIdList);

        // 所有参数放进去
        submitProcessBO.setUserMaps(applyKeyUserMaps);


//        JacksonUtil.toJsonString(submitProcessBO);
        //后面要记录每次请求结果
        CommonResponse<Long> response =  spaceFusionOfficePlatformFeignService.processSubmit(submitProcessBO);
        if(!response.isStatus()){
            log.error("流程提交失败，请检查流程模板配置，message："+response.getMsg());
            throw new InvalidParamException("流程提交失败1，请联系管理员！");
        } else {
            this.lambdaUpdate()
                    .eq(BWaveProcessPlanVersion::getId, processPlanVersion.getId())
                    .set(BWaveProcessPlanVersion::getApplyProcessId, response.getInfo())
                    .update();
        }
    }

    private Map<String, String> getCardMap(BWaveProcessPlanDefinition processPlanDefinition, BWaveProcessPlanVersion processPlanVersion){
        Map<String, String> cardInfoMap = new HashMap<>();
        cardInfoMap.put("definition_name", processPlanDefinition.getName());
        cardInfoMap.put("version_name", processPlanVersion.getVersionName());
        cardInfoMap.put("version_create_at", LocalDateTimeUtil.formatNormal(processPlanVersion.getCreateAt()));
        cardInfoMap.put("version_create_by", spaceFusionBasicFeignService.userBasicMap().getInfo().get(processPlanVersion.getCreateBy()).getNickname());
        return cardInfoMap;
    }

    /**
     * 校验表单是否存在
     */
    private void checkFormExist(List<ProcessPlanNodeSaveDTO> processPlanNodeList) {
        // 获取所有的表单id flatMap
        List<Long> formIdList = processPlanNodeList.stream().map(ProcessPlanNodeSaveDTO::getProcessPlanNodeJoinList).flatMap(List::stream).map(ProcessPlanNodeJoinSaveDTO::getTargetFormId).toList();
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
        Map<Long, SimpleDynamicFormMetadataVO> formInfoIdMap = formInfoList.stream().collect(Collectors.toMap(SimpleDynamicFormMetadataVO::getId, SfDynamicFormMetadataVO -> SfDynamicFormMetadataVO));
        processPlanNodeList.forEach(processPlanNodeSaveDTO -> {
            List<ProcessPlanNodeJoinSaveDTO> processPlanNodeJoinList = processPlanNodeSaveDTO.getProcessPlanNodeJoinList();
            processPlanNodeJoinList.forEach(processPlanNodeJoinSaveDTO -> {
                SimpleDynamicFormMetadataVO sfDynamicFormMetadataVO = formInfoIdMap.get(processPlanNodeJoinSaveDTO.getTargetFormId());
                if(Objects.isNull(sfDynamicFormMetadataVO)){
                    throw new InvalidParamException("表单信息不存在,id:" + processPlanNodeJoinSaveDTO.getTargetFormId());
                }
                if(Integer.valueOf(1).equals(sfDynamicFormMetadataVO.getDelFlag())){
                    throw new InvalidParamException("节点：["+processPlanNodeSaveDTO.getName()+"]关联的表单信息已删除,名称:" + sfDynamicFormMetadataVO.getFormName());
                }
            });
        });


    }
}