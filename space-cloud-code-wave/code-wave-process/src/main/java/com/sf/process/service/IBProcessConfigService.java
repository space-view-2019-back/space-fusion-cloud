package com.sf.process.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.sf.process.model.dto.ProcessConvertRequestDTO;
import com.sf.process.model.dto.ProcessQueryDTO;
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
}
