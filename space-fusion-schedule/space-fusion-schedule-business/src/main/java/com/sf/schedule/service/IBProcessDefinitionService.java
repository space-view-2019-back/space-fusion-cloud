package com.sf.schedule.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.sf.schedule.model.dto.ProcessDefinitionCreateDTO;
import com.sf.schedule.model.dto.ProcessVersionQueryDTO;
import com.sf.schedule.model.dto.QueryProcessDefinitionDetailByBusDTO;
import com.sf.schedule.model.entity.BProcessDefinition;
import com.sf.schedule.model.vo.ProcessDefinitionVO;
import com.sf.schedule.model.vo.ProcessVersionVO;
import com.sf.schedule.model.vo.ProcessConfigInfo;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * <p>
 * 流程定义表，存储流程的基本定义信息 服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-12
 */
public interface IBProcessDefinitionService extends IService<BProcessDefinition> {

    /**
     * 创建流程定义
     *
     * @param createDTO 创建请求
     * @return 流程定义ID
     */
    Long createProcessDefinition(ProcessDefinitionCreateDTO createDTO);

    /**
     * 根据业务ID和业务类型获取流程定义
     *
     * @param busId 业务ID
     * @param busType 业务类型
     * @return 流程定义
     */
    BProcessDefinition getByBusIdAndType(Long busId, Integer busType);

    /**
     * 分页查询流程定义列表
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    IPage<ProcessDefinitionVO> queryProcessDefinitions(ProcessVersionQueryDTO queryDTO);

    /**
     * 获取流程定义详情
     *
     * @param id 流程定义ID
     * @return 流程定义详情
     */
    ProcessDefinitionVO getProcessDefinitionDetail(Long id);

    /**
     * 获取流程定义的所有版本列表
     *
     * @param processDefinitionId 流程定义ID
     * @return 版本列表
     */
    List<ProcessVersionVO> getProcessVersions(Long processDefinitionId);

    /**
     * 获取流程定义的最新已发布版本
     *
     * @param processDefinitionId 流程定义ID
     * @return 最新已发布版本
     */
    ProcessVersionVO getLatestPublishedVersion(Long processDefinitionId);

    /**
     * 根据业务ID和业务类型获取流程配置（包含流程定义和最新已发布版本）
     *
     * @param busId 业务ID
     * @param busType 业务类型
     * @return 流程配置信息，包含流程定义和最新已发布版本
     */
    ProcessConfigInfo getProcessConfigByBusIdAndType(Long busId, Integer busType);

    BProcessDefinition getProcessDefinitionDetailByBus(QueryProcessDefinitionDetailByBusDTO dto);
}
