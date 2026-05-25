package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.report.AiReportParamExtDTO;
import com.ht.cloud.model.dto.report.ParamReportQueueDTO;
import com.ht.cloud.model.dto.report.QueryParamReportQueueDTO;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.vo.report.ParamReportQueueVO;
import com.ht.cloud.model.vo.report.ReportParamVO;
import com.ht.cloud.service.IBParamReportQueueService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.utils.AiToolsUtil;
import com.ht.cloud.utils.CacheService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;


/**
 * 参数报告接口
 */
@Slf4j
@Tag(name = "paramReport", description = "参数报告接口")
@RestController
@SatPermission(apiDesc = "参数报告接口")
@RequestMapping("/paramReport")
public class ParamReportController {

    @Autowired
    private IDCustomDictService customDictService;

    @Autowired
    private IBParamReportQueueService paramReportQueueService;

    /**
     * 解析参数报告
     */
    @PostMapping(value = "/extParamReport")
    @SatPermission(apiDesc = "解析参数报告")
    public CommonResponse<List<ReportParamVO>> extParamReport(@RequestBody @Valid AiReportParamExtDTO aiReportParamExtDTO) {
        String aiMsg = customDictService.getValue("AI_REPORT_PARAM_EXT");
        String aiRet = AiToolsUtil.callLAiModel(aiReportParamExtDTO.getReportDemo(), aiMsg);
        List<ReportParamVO>   paramVOS =  JacksonUtil.jsonToList(aiRet, ReportParamVO.class);
        if(CollectionUtil.isNotEmpty(paramVOS)) {
            paramVOS.forEach(paramVO -> {
                String paramKey =  String.format("%s_%s",paramVO.getCode() , aiReportParamExtDTO.getSatelliteId());
                BParam param = CacheService.getParamCache(paramKey);
                if(ObjectUtil.isNotNull(param)){
                    paramVO.setKeys(List.of(param.getPkgId(),param.getId()));
                }
            });
            paramVOS.removeIf(item->CollectionUtil.isEmpty(item.getKeys()));
        }
        return CommonResponse.success(paramVOS);
    }

    /**
     * 添加参数报表队列
     */
    @PostMapping(value = "/addReportQueue")
    @SatPermission(apiDesc = "添加参数报表队列")
    public CommonResponse<String> addReportQueue(@RequestBody @Valid ParamReportQueueDTO paramReportQueueDTO) {
        Long userId = SpaceFusionStpUtil.getLoginId();
        String queueNo = paramReportQueueService.addReportQueue(paramReportQueueDTO, userId);
        return CommonResponse.success(queueNo);
    }

    /**
     * 参数报表队列
     */
    @PostMapping(value = "/queueListPage")
    @SatPermission(apiDesc = "参数报表队列")
    public CommonResponse<Page<ParamReportQueueVO>> addReportQueue(@RequestBody @Valid QueryParamReportQueueDTO queryParamReportQueueDTO) {
        queryParamReportQueueDTO.setUserId(SpaceFusionStpUtil.getLoginId());
        Page<ParamReportQueueVO> reportQueueVOPage = paramReportQueueService.listPage(queryParamReportQueueDTO);
        return CommonResponse.success(reportQueueVOPage);
    }

    /**
     * 统计正在处理的的报表队列（包含状态：0-排队中 1-生成中）
     */
    @PostMapping(value = "/countHandleReport")
    @SatPermission(apiDesc = "统计正在处理的的报表队列")
    public CommonResponse<Long> countHandleReport() {
        Long userId =  SpaceFusionStpUtil.getLoginId();
        Long count=  paramReportQueueService.countHandleReport(userId);
        return CommonResponse.success(count);
    }

}