package com.wfms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.wfms.dto.process.QueryWbsProgressProcessDTO;
import com.wfms.dto.user.QueryProcessDTO;
import com.wfms.dto.user.ValidateProcessDTO;
import com.wfms.entity.BProcess;
import com.wfms.vo.process.ProcessTimeVo;
import com.wfms.vo.process.ProcessVo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2023-01-30
 */
public interface IBProcessService extends IService<BProcess> {

    Page<ProcessVo> getListPage(QueryProcessDTO query);

    Map<Long, String> getProcessInfoMap(Set<Long> idSet);

    void validateProcessTime(ValidateProcessDTO processDTO);

    ProcessTimeVo getEndTime(LocalDateTime updateTime, Long processId);

    void removeProcessInfo(Long processId);

    List<BProcess> getWbsProgressProcess(QueryWbsProgressProcessDTO query);
}
