package com.ht.cloud.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.ProcessStatusEnum;
import com.ht.cloud.enums.TemplateTypeEnum;
import com.ht.cloud.model.dto.process.ApplyProcessNodeDTO;
import com.ht.cloud.model.dto.process.QueryProcessDTO;
import com.ht.cloud.model.entity.BProcess;
import com.ht.cloud.dao.mapper.BProcessMapper;
import com.ht.cloud.model.entity.RProcessNode;
import com.ht.cloud.model.vo.ProcessNodeVo;
import com.ht.cloud.service.IBMeetingService;
import com.ht.cloud.service.IBProcessService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBProcessTemplateService;
import com.ht.cloud.service.IRProcessNodeService;
import com.ht.cloud.utils.DingDingUtil;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-02-25
 */
@Service
public class BProcessServiceImpl extends ServiceImpl<BProcessMapper, BProcess> implements IBProcessService {

    @Autowired
    private BProcessMapper bProcessMapper;

    /**
     * 流程模板服务
     */
    @Autowired
    private IBProcessTemplateService processTemplateService;

    /**
     * 流程节点服务
     */
    @Autowired
    private IRProcessNodeService processNodeService;

    @Autowired
    private IBMeetingService meetingService;

    /**
     * @param queryDto
     * @return
     */
    @Override
    public Page<BProcess> listPage(QueryProcessDTO queryDto) {
        return bProcessMapper.listPage(queryDto);
    }

    @Override
    public void saveProcessInfo(BProcess process, Long templateId, List<ProcessNodeVo> validProcessNodeVos, Long loginId) {
        saveProcessInfo(process,templateId,validProcessNodeVos,loginId,new HashMap<>());
    }

    @Override
    public void saveProcessInfo(BProcess process, Long templateId, List<ProcessNodeVo> validProcessNodeVos, Long loginId, Map<String, List<Long>> userMaps) {
        // 验证模板配置并获取处理后的流程节点
        List<ProcessNodeVo> processNodeVos = processTemplateService.validTemplateConfig(templateId, validProcessNodeVos, loginId,userMaps);
        // 构建流程节点列表
        List<RProcessNode> processNodes = new ArrayList<>();
        processNodeVos.forEach(processNodeVo -> {
            if (StrUtil.isNotBlank(processNodeVo.getConfirmInfo()) && !processNodeVo.isFirstSeq()){
                JSONObject jsonObjectCache = JSONObject.parseObject(processNodeVo.getConfirmInfo());
                String inputKey = jsonObjectCache.getString("key");
                jsonObjectCache.put(inputKey,  process.getCustomParamMap().get(inputKey));
                processNodeVo.setConfirmInfo(jsonObjectCache.toString());
            }
            processNodeVo.getHandleInfos().forEach(handleInfo -> {
                processNodes.add(processNodeVo.tranEty(Boolean.TRUE, process.getId(), handleInfo.getId()));
            });
        });
        processNodes.forEach(processNode -> {
            if (processNode.getSequence() == 1) {
                processNode.setNodeStatus(ProcessStatusEnum.IN_PROGRESS);
            }
        });
        save(process);
        processNodeService.saveBatch(processNodes);
        // 完成第一个节点的审批
        processNodeService.applyNode(ApplyProcessNodeDTO.complete(processNodes.getFirst().getId(), loginId));
    }

    @Override
    public void saveEmptyProcess(BProcess process, Long templateId,  Long loginId, Map<String, List<Long>> userMaps) {
        // 验证模板配置并获取处理后的流程节点
        List<ProcessNodeVo> processNodeVos = processTemplateService.emptyTemplateConfig(templateId,loginId,userMaps);
        // 构建流程节点列表
        List<RProcessNode> processNodes = new ArrayList<>();
        processNodeVos.forEach(processNodeVo -> {
            processNodeVo.getHandleInfos().forEach(handleInfo -> {
                processNodes.add(processNodeVo.tranEty(Boolean.FALSE,process.getId(), handleInfo.getId()));
            });
        });
        processNodes.forEach(processNode -> {
            if (processNode.getSequence() == 1) {
                processNode.setNodeStatus(ProcessStatusEnum.IN_PROGRESS);
            }
        });
        save(process);
        processNodeService.saveBatch(processNodes);
        // 完成第一个节点的审批
        processNodeService.applyNode(ApplyProcessNodeDTO.complete(processNodes.getFirst().getId(), loginId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class, propagation = Propagation.REQUIRED)
    public void cancel(Long dataId) {
        boolean update = this.lambdaUpdate()
                .eq(BProcess::getId, dataId)
                // .eq(BProcess::getCreateBy, SpaceFusionStpUtil.getLoginId())
                .set(BProcess::getProcessStatus, ProcessStatusEnum.REVOKED)
                .set(BProcess::getHandleSequence, 0)
                .update();
        if (!update) {
            throw new InvalidParamException("流程取消失败");
        }

        // 查询是否为会议审批
        BProcess process = this.lambdaQuery().eq(BProcess::getId, dataId).one();
        processNodeService.sendCardMessage(process,process.getCreateBy());
        /* 通用参数 */
        Map<String, String> cardParamsMap = new HashMap<>();
        cardParamsMap.put("status", process.getProcessStatus().getDesc());
        cardParamsMap.put("statusImage", process.getProcessStatus().imageName());
        DingDingUtil.dingUtil.updateCardMessage(process.getId().toString(),cardParamsMap);
        if(TemplateTypeEnum.MEETING.equals(process.getType())){
            // 取消会议状态
            meetingService.cancelMeetingFromProcess(process);
            // 如果是会议则发送会议钉钉通知
        }
    }

    @Override
    public BProcess getDetail(Long dataId, Long refId) {
        return bProcessMapper.getDetail(dataId, refId);
    }
}
