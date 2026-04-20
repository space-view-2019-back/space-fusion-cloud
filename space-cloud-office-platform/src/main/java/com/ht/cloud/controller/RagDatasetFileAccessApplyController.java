package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.enums.RagFileAccessApplyStatusEnum;
import com.ht.cloud.model.dto.rag.QueryBRagDatasetFileAccessApplyDTO;
import com.ht.cloud.model.dto.rag.RagDatasetFileAccessApplyDTO;
import com.ht.cloud.model.dto.rag.remoteProcess.RagFileProcessCallbackDTO;
import com.ht.cloud.model.entity.BRagDataset;
import com.ht.cloud.model.vo.rag.BRagDatasetFileAccessApplyVo;
import com.ht.cloud.service.IBRagDatasetFileAccessApplyService;
import com.ht.cloud.service.IBRagDatasetService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.model.bo.process.ProcessCallbackBO;
import com.sf.core.model.enums.ApiTypeEnum;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;

/**
 * 知识库文件可访问性审批管理控制器
 *
 * @author Wh
 * @since 2026-04-09
 */
@Slf4j
@RestController
@RequestMapping("/ragDatasetFileAccessApply")
@SatPermission(apiDesc = "知识库文件可访问性审批")
public class RagDatasetFileAccessApplyController {

    @Autowired
    private IBRagDatasetFileAccessApplyService ragDatasetFileAccessApplyService;

    @Autowired
    private IBRagDatasetService ragDatasetService;

    /**
     * 分页查询列表
     */
    @PostMapping("/getListPage")
    @SatPermission(apiDesc = "分页查询列表")
    public CommonResponse<Page<BRagDatasetFileAccessApplyVo>> getListPage(@Valid @RequestBody QueryBRagDatasetFileAccessApplyDTO query) {
        if(Objects.nonNull(query.getDatasetId())) { // 知识库数据集列表
            BRagDataset ragDataset = ragDatasetService.lambdaQuery().eq(BRagDataset::getId, query.getDatasetId()).one();
            if (Objects.isNull(ragDataset)) {
                return CommonResponse.error("数据集不存在");
            }
            Long loginId = SpaceFusionStpUtil.getLoginId();
            String collaboratorIds = ragDataset.getCollaboratorIds();
            List<Long> collaboratorIdList = JacksonUtil.jsonToList(collaboratorIds, Long.class);
            if (!collaboratorIdList.contains(loginId)) {
                query.setUserId(loginId);
            }
        } else {    // 知识库首页
            query.setUserId(SpaceFusionStpUtil.getLoginId());
        }
        return CommonResponse.success(ragDatasetFileAccessApplyService.getListPage(query));
    }

    /**
     * 发起审批
     */
    @PostMapping("/startProcess")
    @SatPermission(apiDesc = "发起审批")
    public CommonResponse<?> startProcess(@RequestBody @Valid RagDatasetFileAccessApplyDTO dto) {
        dto.setLoginId(SpaceFusionStpUtil.getLoginId());
        return ragDatasetFileAccessApplyService.startProcess(dto);
    }

    /**
     * 审批成功回调
     *
     * @param callbackBO 回调BO
     * @return 发布结果
     */
    @PostMapping("/applyCallBackComplete")
    @SatPermission(apiDesc = "审批成功回调", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> applyCallBackComplete(@RequestBody ProcessCallbackBO callbackBO) {
        log.info("审批成功回调(成功) {}", callbackBO);
        String callbackData = callbackBO.getCallbackData();
        RagFileProcessCallbackDTO dto = JacksonUtil.parseObject(callbackData, RagFileProcessCallbackDTO.class);
        if(Objects.isNull(dto)){
            log.error("OA流程回参不能为null");
            return CommonResponse.error("OA流程回参不能为null");
        }
        log.info("收到审批成功回调，版本 {}", dto);
        try {
            return ragDatasetFileAccessApplyService.applyCallBack(dto, RagFileAccessApplyStatusEnum.APPROVE_PASS);
        } catch (Exception e) {
            log.error("审批成功回调处理失败", e);
            return CommonResponse.error("审批成功回调处理失败：" + e.getMessage());
        }
    }

    /**
     * 审批拒绝回调
     *
     * @param callbackBO 回调BO
     * @return 发布结果
     */
    @PostMapping("/applyCallBackReject")
    @SatPermission(apiDesc = "发布流程策划版本审批拒绝回调", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> applyCallBackReject(@RequestBody ProcessCallbackBO callbackBO) {
        log.info("审批成功回调(拒绝) {}", callbackBO);
        String callbackData = callbackBO.getCallbackData();
        RagFileProcessCallbackDTO dto = JacksonUtil.parseObject(callbackData, RagFileProcessCallbackDTO.class);
        if(Objects.isNull(dto)){
            log.error("OA流程回参不能为null");
            return CommonResponse.error("OA流程回参不能为null");
        }
        log.info("收到审批拒绝回调，版本 {}", dto);
        try {
            return ragDatasetFileAccessApplyService.applyCallBack(dto, RagFileAccessApplyStatusEnum.APPROVE_REJECT);
        } catch (Exception e) {
            log.error("审批拒绝回调处理失败", e);
            return CommonResponse.error("审批拒绝回调处理失败：" + e.getMessage());
        }
    }

    /**
     * 审批取消回调
     *
     * @param callbackBO 回调BO
     * @return 发布结果
     */
    @PostMapping("/applyCallBackCancel")
    @SatPermission(apiDesc = "发布流程策划版本审批拒绝回调", type = ApiTypeEnum.SYSTEM_API)
    public CommonResponse<?> applyCallBackCancel(@RequestBody ProcessCallbackBO callbackBO) {
        log.info("流程处理回调(取消) {}", callbackBO);
        String callbackData = callbackBO.getCallbackData();
        RagFileProcessCallbackDTO dto = JacksonUtil.parseObject(callbackData, RagFileProcessCallbackDTO.class);
        if(Objects.isNull(dto)){
            log.error("OA流程回参不能为null");
            return CommonResponse.error("OA流程回参不能为null");
        }
        log.info("收到审批取消回调，版本 {}", dto);
        try {
            return ragDatasetFileAccessApplyService.applyCallBack(dto, RagFileAccessApplyStatusEnum.CANCEL);
        } catch (Exception e) {
            log.error("审批取消回调处理失败", e);
            return CommonResponse.error("审批取消回调处理失败：" + e.getMessage());
        }
    }

    /**
     * 获取当前用户允许的审批人ID列表
     */
    @PostMapping("/getAllowedApprovalUserIds")
    @SatPermission(apiDesc = "获取当前用户允许的审批人ID列表")
    public CommonResponse<List<Long>> getAllowedApprovalUserIds() {
        Long loginId = SpaceFusionStpUtil.getLoginId();
        List<Long> allowedUserIds = ragDatasetFileAccessApplyService.getAllowedApprovalUserIds(loginId);
        return CommonResponse.success(allowedUserIds);
    }




}