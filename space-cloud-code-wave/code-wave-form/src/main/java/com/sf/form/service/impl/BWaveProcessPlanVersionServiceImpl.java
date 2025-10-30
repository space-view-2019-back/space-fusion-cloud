package com.sf.form.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.sf.form.dao.mapper.BWaveProcessPlanVersionMapper;
import com.sf.form.model.dto.processPlan.ProcessPlanNodeSaveDTO;
import com.sf.form.model.dto.processPlan.ProcessPlanQueryDTO;
import com.sf.form.model.dto.processPlan.ProcessPlanVersionCreateDTO;
import com.sf.form.model.dto.processPlan.ProcessPlanVersionUpdateDTO;
import com.sf.form.model.entity.BWaveProcessPlanDefinition;
import com.sf.form.model.entity.BWaveProcessPlanNode;
import com.sf.form.model.entity.BWaveProcessPlanVersion;
import com.sf.form.model.entity.RWaveProcessPlanNodeJoin;
import com.sf.form.model.enums.ProcessPlanVersionStatus;
import com.sf.form.model.vo.ProcessPlanVersionVO;
import com.sf.form.service.IBWaveProcessPlanDefinitionService;
import com.sf.form.service.IBWaveProcessPlanNodeService;
import com.sf.form.service.IBWaveProcessPlanVersionService;
import com.sf.form.service.IRWaveProcessPlanNodeJoinService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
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
    public Boolean publishProcessPlanVersion(Long versionId) {
        log.info("发布流程策划版本，版本ID：{}", versionId);

        // 检查版本是否存在
        BWaveProcessPlanVersion processPlanVersion = this.getById(versionId);
        if (processPlanVersion == null) {
            throw new InvalidParamException("流程策划版本不存在，ID：" + versionId);
        }

        if (processPlanVersion.getStatus() == ProcessPlanVersionStatus.PUBLISHED) {
            throw new InvalidParamException("该版本已发布");
        }

        // 更新版本为已发布状态
        LambdaUpdateWrapper<BWaveProcessPlanVersion> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(BWaveProcessPlanVersion::getId, versionId)
                .set(BWaveProcessPlanVersion::getStatus, ProcessPlanVersionStatus.PUBLISHED)
                .set(BWaveProcessPlanVersion::getUpdateAt, LocalDateTime.now())
                .set(BWaveProcessPlanVersion::getUpdateBy, SpaceFusionStpUtil.getLoginId());

        boolean result = this.update(updateWrapper);
        if (!result) {
            throw new InvalidParamException("发布流程策划版本失败");
        }

        log.info("流程策划版本发布成功，版本ID：{}", versionId);
        return true;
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

    /**
     * 保存版本关联的节点和关联关系
     */
    private void saveVersionNodesAndJoins(Long processPlanVersionId, List<ProcessPlanNodeSaveDTO> processPlanNodeList) {
        List<ProcessPlanNodeSaveDTO> sortedNodes = processPlanNodeList.stream()
                .sorted((o1, o2) -> Integer.compare(o1.getSequence(), o2.getSequence()))
                .collect(Collectors.toList());

        List<BWaveProcessPlanNode> waveProcessPlanNodeSaveList = new ArrayList<>();
        List<RWaveProcessPlanNodeJoin> waveProcessPlanNodeJoinSaveList = new ArrayList<>();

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
    }

    /**
     * 删除版本关联的节点和关联关系
     */
    private void deleteVersionNodesAndJoins(Long processPlanVersionId) {
        // 先删除关联
        LambdaQueryWrapper<RWaveProcessPlanNodeJoin> joinWrapper = new LambdaQueryWrapper<>();
        joinWrapper.eq(RWaveProcessPlanNodeJoin::getProcessPlanVersionId, processPlanVersionId);
        boolean removeNodeJoin = waveProcessPlanNodeJoinService.remove(joinWrapper);
        if (!removeNodeJoin) {
            log.warn("删除流程策划节点关联数据为空，版本ID：{}", processPlanVersionId);
            throw new InvalidParamException("处理流程策划节点关联数据失败");
        }

        // 再删除节点
        LambdaQueryWrapper<BWaveProcessPlanNode> nodeWrapper = new LambdaQueryWrapper<>();
        nodeWrapper.eq(BWaveProcessPlanNode::getProcessPlanVersionId, processPlanVersionId);
        boolean removePlanNode = waveProcessPlanNodeService.remove(nodeWrapper);
        if (!removePlanNode) {
            log.warn("删除流程策划节点数据为空，版本ID：{}", processPlanVersionId);
            throw new InvalidParamException("处理流程策划节点数据失败");
        }
    }
}