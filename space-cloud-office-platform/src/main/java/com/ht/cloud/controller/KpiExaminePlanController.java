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
    public CommonResponse<Boolean> revoke(@RequestParam(name = "id") Long id) {
        //查询是否存在
        BKpiExaminePlan kpiExaminePlanOld = kpiExaminePlanService.lambdaQuery().eq(BKpiExaminePlan::getId, id).one();
        if (Objects.isNull(kpiExaminePlanOld)) {
            throw new InvalidParamException("计划不存在");
        }
        // 校验状态
        if (!KpiExaminePlanStatusEnum.PUBLISHED.equals(kpiExaminePlanOld.getPushStatus())) {
            throw new InvalidParamException("计划未发布");
        }
        LocalDate nowDate = LocalDate.now();
        // 超过评估结束时间不能撤回
        if (kpiExaminePlanOld.getCommentEndDate().isBefore(nowDate)) {
            throw new InvalidParamException("计划已结束，无法撤回！");
        }
        boolean update = kpiExaminePlanService.lambdaUpdate().eq(BKpiExaminePlan::getId, id)
                .eq(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.PUBLISHED)
                .set(BKpiExaminePlan::getPushStatus, KpiExaminePlanStatusEnum.WITHDRAWN).update();
        if (!update) {
            throw new InvalidParamException("计划撤回失败！");
        }
        return CommonResponse.success();
    }


}
