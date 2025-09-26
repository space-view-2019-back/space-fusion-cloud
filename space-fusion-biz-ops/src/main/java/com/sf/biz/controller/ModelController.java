package com.sf.biz.controller;

import com.sf.biz.model.dto.model.QueryModelSelectVO;
import com.sf.biz.model.vo.contract.ContractPlanVO;
import com.sf.biz.service.feign.SpaceFusionProductionPlanningFeignService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.vo.VueSelectVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 型号接口
 */
@Slf4j
@RestController
@RequestMapping("/model")
@SatPermission(apiDesc = "型号接口")
@RequiredArgsConstructor
@Validated
public class ModelController {

    /**
     * 生产计划微服务Feign客户端
     * 用于调用生产计划相关的远程服务
     */
    @Autowired
    private SpaceFusionProductionPlanningFeignService spaceFusionProductionPlanningFeignService;

    /**
     * 获取型号选择列表
     * <p>
     * 获取所有可用的型号信息，用于下拉选择框等场景。
     * 返回的数据格式为VueSelectVO，便于前端Vue组件使用。
     * </p>
     * 
     * @return CommonResponse<List<VueSelectVO>> 包含型号选择列表的通用响应对象
     * @apiNote 该接口返回所有可用的型号信息，无筛选条件
     */
    @SatPermission(apiDesc = "获取型号选择列表")
    @PostMapping("/getModelSelect")
    public CommonResponse<List<VueSelectVO>> getModelSelect() {
        log.info("开始获取型号选择列表");
        CommonResponse<List<VueSelectVO>> response = spaceFusionProductionPlanningFeignService.getModelSelect();
        log.info("获取型号选择列表完成，返回数据条数: {}", 
                response.getInfo() != null ? response.getInfo().size() : 0);
        return response;
    }

    /**
     * 根据条件获取计划型号选择列表
     * <p>
     * 根据传入的查询条件获取符合条件的型号信息列表。
     * 支持多种筛选条件，如型号名称、状态等。
     * </p>
     * 
     * @param queryModelSelectVO 查询条件对象，包含各种筛选参数
     * @return CommonResponse<List<VueSelectVO>> 包含符合条件的型号选择列表的通用响应对象
     * @throws jakarta.validation.ConstraintViolationException 当参数验证失败时抛出
     * @apiNote 该接口支持按条件筛选型号信息，提高查询效率
     */
    @SatPermission(apiDesc = "根据条件获取计划型号选择列表")
    @PostMapping("/contractPlanList")
    public CommonResponse<List<ContractPlanVO>> contractPlanList(@Valid @RequestBody QueryModelSelectVO queryModelSelectVO) {
        log.info("开始根据条件获取计划型号选择列表，查询条件: {}", queryModelSelectVO);
        CommonResponse<List<ContractPlanVO>> response = spaceFusionProductionPlanningFeignService.contractPlanList(queryModelSelectVO);
        log.info("根据条件获取计划型号选择列表完成，返回数据条数: {}", 
                response.getInfo() != null ? response.getInfo().size() : 0);
        return response;
    }
}
