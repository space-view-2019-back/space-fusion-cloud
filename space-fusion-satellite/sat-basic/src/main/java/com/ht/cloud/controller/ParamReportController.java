package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.report.*;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.model.entity.BParamReport;
import com.ht.cloud.model.entity.BParamReportQueue;
import com.ht.cloud.model.vo.report.*;
import com.ht.cloud.service.IBParamReportQueueService;
import com.ht.cloud.service.IBParamReportService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.utils.AiToolsUtil;
import com.ht.cloud.utils.CacheService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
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

    @Autowired
    private IBParamReportService paramReportService;

    /**
     * 参数规则提取
     */
    @Operation(summary = "参数规则提取", description = "根据报告样例AI提取参数规则")
    @PostMapping(value = "/extParam")
    @SatPermission(apiDesc = "参数规则提取")
    public CommonResponse<ReportExtParamVO> extParam(@RequestBody @Valid AiReportParamExtDTO aiReportParamExtDTO) {
        String aiMsg = customDictService.getValue("AI_REPORT_PARAM_EXT");
        String aiRet = AiToolsUtil.callLAiModel(aiReportParamExtDTO.getReportDemo(), aiMsg);
        ReportExtParamVO extParamVO = JacksonUtil.parseObject(aiRet, ReportExtParamVO.class);
        if (ObjectUtil.isNotNull(extParamVO)) {
            List<ReportParamVO> paramVOS = extParamVO.getCodeList();
            if (CollectionUtil.isNotEmpty(paramVOS)) {
                paramVOS.forEach(paramVO -> {
                    String paramKey = String.format("%s_%s", paramVO.getParaCode(), aiReportParamExtDTO.getSatelliteId());
                    BParam param = CacheService.getParamCache(paramKey);
                    if(ObjectUtil.isNotNull(param)){
                        paramVO.setKeys(List.of(param.getPkgId(),param.getId()));
                        paramVO.setParaName(param.getParaName());
                    }

                });
                paramVOS.removeIf(item->CollectionUtil.isEmpty(item.getKeys()));
            }
        }
        return CommonResponse.success(extParamVO);
    }

    /**
     * 添加参数报表队列
     */
    @Operation(summary = "添加参数报表队列", description = "新增参数报表生成队列任务")
    @PostMapping(value = "/addReportQueue")
    @SatPermission(apiDesc = "添加参数报表队列")
    public CommonResponse<String> addReportQueue(@RequestBody @Valid ParamReportQueueDTO paramReportQueueDTO) {
        Long userId = SpaceFusionStpUtil.getLoginId();
        String queueNo = paramReportQueueService.addReportQueue(paramReportQueueDTO, userId);
        return CommonResponse.success(queueNo);
    }

//    /**
//     * 参数报表队列
//     */
//    @PostMapping(value = "/queueListPage")
//    @SatPermission(apiDesc = "参数报表队列")
//    public CommonResponse<Page<ParamReportQueueVO>> queueListPage(@RequestBody @Valid QueryParamReportQueueDTO queryParamReportQueueDTO) {
//        queryParamReportQueueDTO.setUserId(SpaceFusionStpUtil.getLoginId());
//        Page<ParamReportQueueVO> reportQueueVOPage = paramReportQueueService.listPage(queryParamReportQueueDTO);
//        return CommonResponse.success(reportQueueVOPage);
//    }
//
//    /**
//     * 统计正在处理的的报表队列（包含状态：0-排队中 1-生成中）
//     */
//    @PostMapping(value = "/countHandleReport")
//    @SatPermission(apiDesc = "统计正在处理的的报表队列")
//    public CommonResponse<Long> countHandleReport() {
//        Long userId = SpaceFusionStpUtil.getLoginId();
//        Long count = paramReportQueueService.countHandleReport(userId);
//        return CommonResponse.success(count);
//    }

    /**
     * 查询参数报表列表
     */
    @Operation(summary = "查询参数报表列表", description = "分页查询参数报表列表")
    @PostMapping(value = "/reportListPage")
    @SatPermission(apiDesc = "查询参数报表列表")
    public CommonResponse<Page<ParamReportDetailVO>> reportListPage(@RequestBody @Valid QueryParamReportDTO queryParamReportQueueDTO) {
        if(SpaceFusionStpUtil.isCommonUser()){
            queryParamReportQueueDTO.setLoginId(SpaceFusionStpUtil.getLoginId());
        }
        Page<ParamReportDetailVO> reportDetailVOPage = paramReportService.listPage(queryParamReportQueueDTO);
        return CommonResponse.success(reportDetailVOPage);
    }


    /**
     * 报表分享
     */
    @Operation(summary = "报表分享", description = "分享参数报表给指定用户")
    @PostMapping(value = "/shareReport")
    @SatPermission(apiDesc = "报表分享")
    public CommonResponse<String> shareReport(@RequestBody @Valid ShareReportDTO shareReportDTO) {
        shareReportDTO.setLoginId(SpaceFusionStpUtil.getLoginId());
        paramReportService.shareReport(shareReportDTO);
        return CommonResponse.success();
    }

    /**
     * 删除报表
     */
    @Operation(summary = "删除报表", description = "根据报表ID删除参数报表")
    @PostMapping(value = "/deleteReport")
    @SatPermission(apiDesc = "删除报表")
    public CommonResponse<String> deleteReport(@RequestBody @Valid DeleteReportDTO deleteReportDTO) {
        boolean ret =  paramReportService.lambdaUpdate()
                .in(BParamReport::getId,deleteReportDTO.getReportIds())
                .eq(!SpaceFusionStpUtil.isCommonUser(),BParamReport::getCreatedBy,SpaceFusionStpUtil.getLoginId())
                .remove();
        if(!ret){
            return CommonResponse.error("删除失败");
        }
        return CommonResponse.success();
    }

    /**
     * 报表数据预览
     */
    @Operation(summary = "报表数据预览", description = "预览参数报表数据内容")
    @PostMapping(value = "/reportPreview")
    @SatPermission(apiDesc = "报表数据预览")
    public CommonResponse<ParamReportDataVO> reportPreview(@RequestBody @Valid ReportPreviewDTO previewDTO) {
        BParamReport paramReport = paramReportService.getById(previewDTO.getReportId());
        if (ObjectUtil.isNull(paramReport)) {
            return CommonResponse.error("reportId: 不存在");
        }
        if(StrUtil.isNotBlank(paramReport.getReportContent())){
            ParamReportDataVO paramReportDataVO =  JacksonUtil.parseObject(paramReport.getReportContent(), ParamReportDataVO.class);
            assert paramReportDataVO != null;
            paramReportDataVO.setDataMap(JacksonUtil.jsonToMap(paramReport.getReportData(), String.class,String.class));
            return CommonResponse.success(paramReportDataVO);
        }
        ParamReportDataVO paramReportDataVO = new ParamReportDataVO(JacksonUtil.parseObject(paramReport.getReportCondition(), ParamReportQueueDTO.class));
        paramReportDataVO.setDataMap(JacksonUtil.jsonToMap(paramReport.getReportData(), String.class,String.class));
        return CommonResponse.success(paramReportDataVO);
    }

    /**
     * 报表条件预览
     */
    @Operation(summary = "报表条件预览", description = "预览参数报表生成条件")
    @PostMapping(value = "/conditionPreview")
    @SatPermission(apiDesc = "报表条件预览")
    public CommonResponse<ParamReportQueueDTO> conditionPreview(@RequestBody @Valid ReportPreviewDTO previewDTO) {
        BParamReport paramReport = paramReportService.getById(previewDTO.getReportId());
        if (ObjectUtil.isNull(paramReport)) {
            return CommonResponse.error("reportId: 不存在");
        }
        BParamReportQueue paramReportQueue = paramReportQueueService.getById(paramReport.getReportQueueId());
        return CommonResponse.success(JacksonUtil.parseObject(paramReportQueue.getQueryCondition(), ParamReportQueueDTO.class));
    }


    /**
     * 报表数据保存
     */
    @Operation(summary = "报表数据保存", description = "保存参数报表数据内容")
    @PostMapping(value = "/saveReport")
    @SatPermission(apiDesc = "报表数据保存")
    public CommonResponse<String> saveReport(@RequestBody @Valid SaveParamReportDTO saveParamReportDTO) {
        BParamReport paramReport = paramReportService.getById(saveParamReportDTO.getReportId());
        if (ObjectUtil.isNull(paramReport)) {
            return CommonResponse.error("reportId: 不存在");
        }
        paramReportService.lambdaUpdate().eq(BParamReport::getId,saveParamReportDTO.getReportId())
                .set(BParamReport::getReportContent,JacksonUtil.toJsonString(saveParamReportDTO.getReportData()))
                .set(BParamReport::getUpdatedAt, LocalDateTime.now())
                .update();
        return CommonResponse.success();
    }

}