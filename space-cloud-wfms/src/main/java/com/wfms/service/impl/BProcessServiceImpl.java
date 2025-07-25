package com.wfms.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wfms.dao.mapper.BProcessMapper;
import com.wfms.dto.process.QueryWbsProgressProcessDTO;
import com.wfms.dto.user.QueryProcessDTO;
import com.wfms.dto.user.ValidateProcessDTO;
import com.wfms.entity.BProcess;
import com.wfms.entity.BProcessNode;
import com.wfms.entity.SProcessNodeLog;
import com.sf.core.exception.InvalidParamException;
import com.wfms.exception.InvalidProcessException;
import com.wfms.service.IBProcessNodeService;
import com.wfms.service.IBProcessService;
import com.wfms.service.IRNodeJoinService;
import com.wfms.service.ISProcessNodeLogService;
import com.wfms.util.JacksonUtil;
import com.wfms.vo.process.NodeJoinVo;
import com.wfms.vo.process.ProcessTimeVo;
import com.wfms.vo.process.ProcessVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2023-01-30
 */
@Service
public class BProcessServiceImpl extends ServiceImpl<BProcessMapper, BProcess> implements IBProcessService {

    @Autowired
    private BProcessMapper processMapper;

    @Autowired
    private IBProcessNodeService processNodeService;

    @Autowired
    private ISProcessNodeLogService processNodeLogService;

    @Autowired
    private IRNodeJoinService nodeJoinService;

    @Override
    public Page<ProcessVo> getListPage(QueryProcessDTO query) {
        if (null != query.getHolidayCfg()) {
            query.setQueryHolidayCfg(JacksonUtil.toJsonString(query.getHolidayCfg()));
        }
        return processMapper.getListPage(query);
    }

    @Override
    public Map<Long, String> getProcessInfoMap(Set<Long> idSet) {
        if (CollectionUtil.isEmpty(idSet)) {
            return new HashMap<>();
        }
        return lambdaQuery().select(BProcess::getId, BProcess::getName).in(BProcess::getId, idSet).list().stream().collect(Collectors.toMap(BProcess::getId, BProcess::getName));
    }

    @Override
    public void validateProcessTime(ValidateProcessDTO processDTO) {
        long count = lambdaQuery().eq(BProcess::getUpdateTime, processDTO.getProcessTime()).eq(BProcess::getId, processDTO.getProcessId()).count();
        if (count < 1) {
            throw new InvalidProcessException();
        }
    }


    @Override
    public ProcessTimeVo getEndTime(LocalDateTime updateTime, Long processId) {
        ProcessTimeVo timeVo = new ProcessTimeVo(updateTime);
        BProcess process = lambdaQuery().select(BProcess::getEndTime, BProcess::getId).eq(BProcess::getId, processId).one();
        timeVo.setProcessEndTime(process.getEndTime());
        return timeVo;
    }

    @Override
    public void removeProcessInfo(Long processId) {
        //关联移除：
        Map<Long, List<NodeJoinVo>> processNameMap = nodeJoinService.getNodeJoinMap(processId);
        if (CollectionUtil.isNotEmpty(processNameMap)) {
            throw new InvalidParamException("流程下存在多级关联，请先解除关联");
        }
        lambdaUpdate().eq(BProcess::getId, processId).remove();
        //流程节点移除
        processNodeService.lambdaUpdate().eq(BProcessNode::getProcessId, processId).remove();
        //节点日志移除
        processNodeLogService.lambdaUpdate().eq(SProcessNodeLog::getProcessId, processId).remove();
    }

    @Override
    public List<BProcess> getWbsProgressProcess(QueryWbsProgressProcessDTO query) {
        return processMapper.getWbsProgressProcess(query);
    }

}
