package com.sf.process.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.process.model.dto.ProcessConvertRequestDTO;
import com.sf.process.model.dto.ProcessQueryDTO;
import com.sf.process.model.dto.ProcessSaveDTO;
import com.sf.process.model.dto.ProcessUpdateDTO;
import com.sf.process.model.dto.ProcessBasicInfoDTO;
import com.sf.process.model.dto.ProcessDataDTO;
import com.sf.process.model.entity.BProcessConfig;
import com.sf.process.model.vo.ProcessConvertResponseVO;

/**
 * <p>
 * 流程配置服务类
 * </p>
 *
 * @author Wh
 * @since 2025-09-08
 */
public interface IBProcessConfigService extends IService<BProcessConfig> {

    /**
     * 转换钉钉流程JSON为BPMN XML
     *
     * @param request 转换请求
     * @return 转换结果
     */
    ProcessConvertResponseVO convertDingTalkToBpmn(ProcessConvertRequestDTO request);

    /**
     * 分页查询转换记录
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    IPage<BProcessConfig> queryConversions(ProcessQueryDTO queryDTO);

    /**
     * 根据ID查询转换记录详情
     *
     * @param id 记录ID
     * @return 转换记录
     */
    BProcessConfig getConversionById(Long id);

    /**
     * 根据业务ID获取流程配置
     *
     * @param busId 业务ID
     * @return 流程配置
     */
    BProcessConfig getByBusId(Long busId);

    /**
     * 保存流程配置
     *
     * @param saveDTO 保存请求
     * @return 流程配置ID
     */
    Long saveProcess(ProcessSaveDTO saveDTO);

    /**
     * 更新流程配置
     *
     * @param updateDTO 更新请求
     * @return 是否更新成功
     */
    Boolean updateProcess(ProcessUpdateDTO updateDTO);

    /**
     * 发布流程
     *
     * @param id 流程配置ID
     * @return 是否发布成功
     */
    Boolean publishProcess(Long id);

    /**
     * 删除流程配置
     *
     * @param id 流程配置ID
     * @return 是否删除成功
     */
    Boolean deleteProcess(Long id);

    /**
     * 取消发布流程（从引擎中移除但保留配置）
     *
     * @param id 流程配置ID
     * @return 是否取消发布成功
     */
    Boolean unpublishProcess(Long id);

    /**
     * 第一步：保存流程基本信息（流程名称、业务ID、业务类型）
     *
     * @param basicInfoDTO 基本信息保存请求
     * @return 流程配置ID
     */
    Long saveProcessBasicInfo(ProcessBasicInfoDTO basicInfoDTO);

    /**
     * 第二步：保存流程数据（流程定义JSON）
     *
     * @param dataDTO 流程数据保存请求
     * @return 是否保存成功
     */
    Boolean saveProcessData(ProcessDataDTO dataDTO);

    /**
     * 检查是否有相关流程实例
     *
     * @param configId 流程配置ID
     * @return 是否有相关流程实例
     */
    Boolean hasRelatedProcesses(Long configId);
}
