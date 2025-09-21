package com.ht.cloud.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiExaminePlanStatusEnum;
import com.ht.cloud.model.dto.kpi.QueryKpiExaminePlanDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageVo;
import com.ht.cloud.service.IBKpiExaminePlanService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * KPI考核计划控制器
 * @author chenpeihua
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "KPI考核计划控制器", satellite = false)
@RequestMapping("/kpiExaminePlan")
public class KpiExaminePlanController {
    @Autowired
    private IBKpiExaminePlanService kpiExaminePlanService;

    /**
     * KPI考核计划分页列表
     * @param dto
     * @return
     */
    @SatPermission(apiDesc = "KPI考核计划分页列表", satellite = false)
    @PostMapping("/listPage")
    public CommonResponse<Page<KpiExaminePlanPageVo>> listPage(@RequestBody QueryKpiExaminePlanDTO dto) {
        boolean isCommonUser = SpaceFusionStpUtil.isCommonUser();
        if(isCommonUser){
            dto.setUserId(SpaceFusionStpUtil.getLoginId());
        }else {
            dto.setUserId(null);
        }
        return CommonResponse.success(kpiExaminePlanService.listPage(dto));
    }

    /**
     * 撤回计划
     */
    @SatPermission(apiDesc = "撤回计划", satellite = false)
    @PostMapping("/revoke")
    public CommonResponse<?> revoke(@RequestParam(name = "id") Long id) {
        return kpiExaminePlanService.revoke(id);
    }

    /**
     * 计划归档
     */
    @SatPermission(apiDesc = "计划归档", satellite = false)
    @PostMapping("/archive")
    public CommonResponse<?> archive(@RequestParam(name = "id") Long id) {
        return kpiExaminePlanService.archive(id);
    }

    /**
     * 复制计划
     */
    @SatPermission(apiDesc = "复制计划", satellite = false)
    @PostMapping("/copyPlan")
    public CommonResponse<?> copyPlan(@RequestParam(name = "id") Long id) {
        return kpiExaminePlanService.copyPlan(id);
    }

    /**
     * 删除计划
     */
    @SatPermission(apiDesc = "删除计划", satellite = false)
    @PostMapping("/delete")
    public CommonResponse<?> delete(@RequestParam(name = "id") Long id) {
        return kpiExaminePlanService.deleteData(id);
    }


}
