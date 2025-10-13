package com.ht.cloud.controller;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.KpiExaminePlanStatusEnum;
import com.ht.cloud.enums.KpiUserKpiDetailStatusEnum;
import com.ht.cloud.model.dto.kpi.KpiGradeScaleDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentParentDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentReviewBatchDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentReviewDTO;
import com.ht.cloud.model.dto.kpi.KpiUserCommentUserConfirmDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiExaminePlanDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserDetailDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailReviewDTO;
import com.ht.cloud.model.dto.kpi.QueryKpiUserKpiDetailUserConfirmDTO;
import com.ht.cloud.model.entity.BKpiExaminePlan;
import com.ht.cloud.model.entity.RUserKpiDetail;
import com.ht.cloud.model.vo.kpi.KpiCommentVo;
import com.ht.cloud.model.vo.kpi.KpiExaminePlanPageVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageReviewVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageUserConfirmVo;
import com.ht.cloud.model.vo.kpi.KpiUserKpiDetailPageVo;
import com.ht.cloud.service.IBKpiExaminePlanService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.IRUserKpiDetailService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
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
@SatPermission(apiDesc = "KPI用户绩效考核控制器")
@RequestMapping("/kpiUser")
public class KpiUserController {

    @Autowired
    private IDCustomDictService dictService;

    @Autowired
    private IRUserKpiDetailService userKpiDetailService;


    /**
     * 查看评分标准
     */
    @SatPermission(apiDesc = "查看评分标准")
    @PostMapping("/getScoreStandard")
    public CommonResponse<List<KpiGradeScaleDTO>> getScoreStandard() {
        String kpiGradeJson = dictService.getValue("KPI_GRADE");
        if(StrUtil.isBlank(kpiGradeJson)){
            return CommonResponse.error("评分标准不存在，请联系管理员！");
        }
        List<KpiGradeScaleDTO> kpiGradeScaleDTOList = JacksonUtil.jsonToList(kpiGradeJson, KpiGradeScaleDTO.class);
        return CommonResponse.success(kpiGradeScaleDTOList);
    }

    /**
     * 评分列表
     */
    @SatPermission(apiDesc = "评分列表")
    @PostMapping("/listPage")
    public CommonResponse<Page<KpiUserKpiDetailPageVo>> listPage(@RequestBody QueryKpiUserKpiDetailDTO queryDto) {
        // 校验
        queryDto.valid();
        // 赋值
        queryDto.setUserId(SpaceFusionStpUtil.getLoginId());
        Page<KpiUserKpiDetailPageVo> dataPage = userKpiDetailService.listPage(queryDto);
        return CommonResponse.success(dataPage);
    }

    /**
     * 评分详情（去评分）
     */
    @SatPermission(apiDesc = "评分详情（去评分）")
    @PostMapping("/detail")
    public CommonResponse<KpiCommentVo> detail(@Valid @RequestBody QueryKpiUserDetailDTO dto) {
        return userKpiDetailService.detail(dto);
    }

    /**
     * 提交评分或者提交草稿
     */
    @SatPermission(apiDesc = "提交评分或者提交草稿")
    @PostMapping("/submit")
    public CommonResponse<?> submit(@Valid @RequestBody KpiUserCommentDTO kpiUserCommentDTO) {

        KpiUserKpiDetailStatusEnum status = kpiUserCommentDTO.getStatus();
        KpiUserKpiDetailStatusEnum.validCommentEvaluate(status);

        return userKpiDetailService.submit(kpiUserCommentDTO);
    }

    /**
     * 第二层节点以上提交评分或者提交草稿
     */
/*    @SatPermission(apiDesc = "提交评分或者提交草稿")
    @PostMapping("/submitParent")
    public CommonResponse<?> submitParent(@Valid @RequestBody KpiUserCommentParentDTO dto) {

        KpiUserKpiDetailStatusEnum status = dto.getStatus();
        KpiUserKpiDetailStatusEnum.validCommentEvaluate(status);

        return userKpiDetailService.submitParent(dto);
    }*/

    /**
     * 撤回评分
     */
    @SatPermission(apiDesc = "撤回评分")
    @PostMapping("/withdraw")
    public CommonResponse<?> withdraw(@RequestParam("id") Long id) {
        return userKpiDetailService.withdraw(id);
    }


    /**
     * 复核列表
     */
    @SatPermission(apiDesc = "复核列表")
    @PostMapping("/listPageReview")
    public CommonResponse<Page<KpiUserKpiDetailPageReviewVo>> listPageReview(@Valid @RequestBody QueryKpiUserKpiDetailReviewDTO queryDto) {
        // 赋值
        queryDto.setUserId(SpaceFusionStpUtil.getLoginId());
        Page<KpiUserKpiDetailPageReviewVo> dataPage = userKpiDetailService.listPageReview(queryDto);
        return CommonResponse.success(dataPage);
    }

    /**
     * 提交复核结果
     */
    @SatPermission(apiDesc = "提交复核结果")
    @PostMapping("/submitReview")
    public CommonResponse<?> submitReview(@Valid @RequestBody KpiUserCommentReviewDTO dto) {
        dto.valid();
        userKpiDetailService.submitReview(dto);
        return CommonResponse.success();
    }

    /**
     * 批量提交复核结果
     */
    @SatPermission(apiDesc = "批量提交复核结果")
    @PostMapping("/batchSubmitReview")
    public CommonResponse<?> batchSubmitReview(@Valid @RequestBody KpiUserCommentReviewBatchDTO dto) {
        dto.valid();
        List<Long> idList = dto.getIdList();
        // 记录失败字符串
        StringBuilder failMsg = new StringBuilder();
        idList.forEach(id -> {
            KpiUserCommentReviewDTO reviewDTO = new KpiUserCommentReviewDTO();
            reviewDTO.setId(id);
            reviewDTO.setReviewType(dto.getReviewType());
            reviewDTO.setReviewLevel(dto.getReviewLevel());
            try {
                userKpiDetailService.submitReview(reviewDTO);
            } catch (InvalidParamException e) {
                log.error("部分提交复核失败id："+ id, e);
                // id加原因
                failMsg.append(id).append(":").append(e.getMessage()).append(",");
            } catch (Exception e) {
                log.error("部分提交复核失败id："+ id, e);
                failMsg.append(id).append(",");
            }
        });
        if(failMsg.length() > 0){
            failMsg.deleteCharAt(failMsg.length() - 1);
            return CommonResponse.success("部分提交复核失败：" + failMsg.toString());
        }
        return CommonResponse.success();
    }

    /**
     * 获取用户确认列表
     */
    @SatPermission(apiDesc = "获取用户确认列表")
    @PostMapping("/listPageUserConfirm")
    public CommonResponse<Page<KpiUserKpiDetailPageUserConfirmVo>> listPageUserConfirm() {
        QueryKpiUserKpiDetailUserConfirmDTO dto = new QueryKpiUserKpiDetailUserConfirmDTO();
        // 赋值
        dto.setUserId(SpaceFusionStpUtil.getLoginId());
        Page<KpiUserKpiDetailPageUserConfirmVo> dataPage = userKpiDetailService.listPageUserConfirm(dto);
        return CommonResponse.success(dataPage);
    }

    /**
     * 用户确认结果（确定/有异议）
     */
    @SatPermission(apiDesc = "用户确认结果")
    @PostMapping("/userConfirm")
    public CommonResponse<?> userConfirm(@Valid @RequestBody KpiUserCommentUserConfirmDTO dto) {
        return userKpiDetailService.userConfirm(dto);
    }

    /**
     * 获取当前记录的状态(用于前端判断打开卡片路径)
     */
    @SatPermission(apiDesc = "获取当前记录的状态(用于前端判断打开卡片路径)")
    @PostMapping("/getStatus")
    public CommonResponse<KpiUserKpiDetailStatusEnum> getStatus(@RequestParam("id") Long id) {
        RUserKpiDetail userKpiDetail = userKpiDetailService.lambdaQuery().eq(RUserKpiDetail::getId, id).one();
        if (Objects.isNull(userKpiDetail)) {
            return CommonResponse.error("记录不存在！");
        }
        return CommonResponse.success(userKpiDetail.getStatus());
    }


}
