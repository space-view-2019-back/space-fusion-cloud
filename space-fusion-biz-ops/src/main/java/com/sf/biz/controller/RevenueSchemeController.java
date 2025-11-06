package com.sf.biz.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.sf.biz.model.dto.process.RemoveProcessDTO;
import com.sf.biz.model.dto.receivable.SchemeNodeDTO;
import com.sf.biz.model.dto.revenue.SchemeCreateDTO;
import com.sf.biz.model.dto.revenue.SchemeQueryDTO;
import com.sf.biz.model.dto.revenue.SchemeUpdateDTO;
import com.sf.biz.model.entity.RContractNodes;
import com.sf.biz.model.entity.RRevenueSchemeNode;
import com.sf.biz.model.vo.revenue.SchemeQueryVO;
import com.sf.biz.service.IBRevenueSchemeService;
import com.sf.biz.service.IRRevenueSchemeNodeService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


/**
 * 收入计划接口
 */
@Slf4j
@RestController
@RequestMapping("/revenue-scheme")
@SatPermission(apiDesc = "收入计划接口")
@RequiredArgsConstructor
@Validated
public class RevenueSchemeController {

    @Autowired
    private IBRevenueSchemeService revenueSchemeService;

    @Autowired
    private IRRevenueSchemeNodeService revenueSchemeNodeService;


    /**
     * 创建收入计划
     *
     * @param createDTO 收入计划DTO
     * @return 收入计划ID
     */
    @SatPermission(apiDesc = "创建合同")
    @PostMapping("/create")
    public CommonResponse<Long> create(@Valid @RequestBody SchemeCreateDTO createDTO) {
        log.info("创建收入计划，名称：{}", createDTO.getSchemeName());
        // 设置创建人
        Long contractId = revenueSchemeService.create(createDTO,  SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success(contractId);
    }

    /**
     * 编辑收入计划
     *
     * @param createDTO 编辑收入计划
     * @return 编辑收入计划
     */
    @SatPermission(apiDesc = "编辑收入计划")
    @PostMapping("/update")
    public CommonResponse<Long> update(@Valid @RequestBody SchemeUpdateDTO createDTO) {
        log.info("编辑收入计划，名称：{}", createDTO.getSchemeName());
        // 设置创建人
        Long contractId = revenueSchemeService.updateScheme(createDTO,  SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success(contractId);
    }

    /**
     * 删除收入计划
     * @param removeProcessDTO 删除收入计划
     */
    @SatPermission(apiDesc = "删除收入计划")
    @PostMapping("/remove")
    public CommonResponse<Long> remove(@RequestBody @Valid RemoveProcessDTO removeProcessDTO) {
        // 设置创建人
        revenueSchemeService.removeScheme(removeProcessDTO,SpaceFusionStpUtil.getLoginInfo());
        return CommonResponse.success();
    }


    /**
     * 收入计划查询
     * @param queryDTO 收入计划查询
     */
    @SatPermission(apiDesc = "收入计划查询")
    @PostMapping("/listPage")
    public CommonResponse< Page<SchemeQueryVO> > listPage(@RequestBody @Valid SchemeQueryDTO queryDTO) {
        return CommonResponse.success(revenueSchemeService.listPage(queryDTO));
    }


    /**
     * 收入计划详情
     * @param dataId 数据ID
     */
    @SatPermission(apiDesc = "收入计划详情")
    @PostMapping("/detail")
    public CommonResponse<List<SchemeQueryVO.SchemeNodeVo>> detail(@RequestParam Long dataId) {

        return CommonResponse.success( revenueSchemeNodeService.lambdaQuery().eq(RRevenueSchemeNode::getSchemeId, dataId)
                .eq(RRevenueSchemeNode::getDelFlag, DeleteFlagEnum.NORMAL).list().stream().map(SchemeQueryVO::makeNodeVo).toList());
    }

}
