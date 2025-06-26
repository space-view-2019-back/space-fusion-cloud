package com.ht.cloud.controller;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiExaminePlanStatusEnum;
import com.ht.cloud.model.dto.kpi.KpiGradeScaleDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiExaminePlanDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageVo;
import com.ht.cloud.service.IBKpiExaminePlanService;
import com.ht.cloud.service.IDCustomDictService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * KPI用户绩效考核控制器
 * @author chenpeihua
 */
@Slf4j
@RestController
@SatPermission(apiDesc = "KPI用户绩效考核控制器", satellite = false)
@RequestMapping("/kpiUser")
public class KpiUserController {

    @Autowired
    private IDCustomDictService dictService;


    /**
     * 查看评分标准
     */
    @SatPermission(apiDesc = "查看评分标准", satellite = false)
    @PostMapping("/getScoreStandard")
    public CommonResponse<List<KpiGradeScaleDTO>> getScoreStandard() {
        String kpiGradeJson = dictService.getValue("KPI_GRADE");
        if(StrUtil.isBlank(kpiGradeJson)){
            return CommonResponse.error("评分标准不存在，请联系管理员！");
        }
        List<KpiGradeScaleDTO> kpiGradeScaleDTOList = JacksonUtil.jsonToList(kpiGradeJson, KpiGradeScaleDTO.class);
        return CommonResponse.success(kpiGradeScaleDTOList);
    }


}
