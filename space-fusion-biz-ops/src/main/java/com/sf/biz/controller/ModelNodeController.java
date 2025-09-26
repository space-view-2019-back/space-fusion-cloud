package com.sf.biz.controller;

import com.sf.biz.model.dto.ModelNodeAmountSummaryDTO;
import com.sf.biz.model.dto.ModelNodePageQueryDTO;
import com.sf.biz.model.dto.ModelNodeEditDTO;
import com.sf.biz.model.entity.BModelSummary;
import com.sf.biz.model.entity.RModelNodes;
import com.sf.biz.model.vo.ModelNodeAmountSummaryVO;
import com.sf.biz.model.vo.ModelNodePageVO;
import com.sf.biz.service.IBModelSummaryService;
import com.sf.biz.service.IRModelNodesService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;


/**
 * 型号节点接口
 */
@Slf4j
@RestController
@RequestMapping("/modelNode")
@SatPermission(apiDesc = "型号节点接口")
@RequiredArgsConstructor
@Validated
public class ModelNodeController {

    private final IRModelNodesService modelNodesService;
    private final IBModelSummaryService modelSummaryService;

    /**
     * 添加或修改型号节点金额汇总
     *
     * @param dto 型号节点金额汇总信息
     * @return 操作结果
     */
    @PostMapping("/saveOrUpdateAmountSummary")
    @SatPermission(apiDesc = "添加或修改型号节点金额汇总")
    public CommonResponse<ModelNodeAmountSummaryVO> saveOrUpdateAmountSummary(@RequestBody @Valid ModelNodeAmountSummaryDTO dto) {
        log.info("开始处理型号节点金额汇总请求，modelId: {}, 节点数量: {}", dto.getModelId(), dto.getModelNodes().size());
        
        try {
            // 获取当前登录用户ID
            Long loginUserId = SpaceFusionStpUtil.getLoginId();
            
            // 1. 保存或更新型号节点信息
            modelNodesService.saveOrUpdateModelNodes(dto.getModelId(), dto.getModelNodes(), loginUserId);
            
            // 2. 计算并更新汇总金额
            BModelSummary summary = modelSummaryService.calculateAndUpdatePlannedRevenue(dto.getModelId(), loginUserId);
            
            // 3. 构建返回结果
            ModelNodeAmountSummaryVO result = ModelNodeAmountSummaryVO.builder()
                    .summaryId(summary.getId())
                    .modelId(summary.getModelId())
                    .plannedRevenueAmount(summary.getPlannedRevenueAmount())
                    .confirmedRevenueAmount(summary.getConfirmedRevenueAmount())
                    .createdAt(summary.getCreatedAt())
                    .createdBy(summary.getCreatedBy())
                    .updatedAt(summary.getUpdatedAt())
                    .updatedBy(summary.getUpdatedBy())
                    .build();
            
            log.info("成功处理型号节点金额汇总，modelId: {}, 汇总金额: {}", 
                    dto.getModelId(), summary.getPlannedRevenueAmount());
            
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("处理型号节点金额汇总失败，modelId: {}", dto.getModelId(), e);
            return CommonResponse.error("处理型号节点金额汇总失败：" + e.getMessage());
        }
    }

    /**
     * 分页查询型号节点金额信息
     *
     * @param queryDTO 查询条件
     * @return 分页结果
     */
    @PostMapping("/pageQuery")
    @SatPermission(apiDesc = "分页查询型号节点金额信息")
    public CommonResponse<Page<ModelNodePageVO>> pageQuery(@RequestBody @Valid ModelNodePageQueryDTO queryDTO) {
        log.info("开始分页查询型号节点金额信息，查询条件: {}", queryDTO);
        
        try {
            Page<ModelNodePageVO> result = modelNodesService.pageQuery(queryDTO);
            log.info("分页查询成功，总记录数: {}, 当前页: {}, 每页大小: {}",
                    result.getTotal(), result.getCurrent(), result.getSize());
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("分页查询型号节点金额信息失败", e);
            return CommonResponse.error("分页查询失败：" + e.getMessage());
        }
    }

    /**
     * 编辑单个型号节点
     *
     * @param editDTO 编辑信息
     * @return 操作结果
     */
    @PutMapping("/editNode")
    @SatPermission(apiDesc = "编辑单个型号节点")
    public CommonResponse<ModelNodeAmountSummaryVO> editModelNode(@RequestBody @Valid ModelNodeEditDTO editDTO) {
        log.info("开始编辑型号节点，nodeId: {}, 新金额: {}", editDTO.getId(), editDTO.getNodeAmount());
        
        try {
            // 获取当前登录用户ID
            Long loginUserId = SpaceFusionStpUtil.getLoginId();
            
            // 1. 编辑节点
            RModelNodes updatedNode = modelNodesService.editModelNode(editDTO.getId(), editDTO.getNodeType(), editDTO.getNodeAmount(), loginUserId);
            
            // 2. 重新计算并更新汇总金额
            BModelSummary summary = modelSummaryService.calculateAndUpdatePlannedRevenue(updatedNode.getModelId(), loginUserId);
            
            // 3. 构建返回结果
            ModelNodeAmountSummaryVO result = ModelNodeAmountSummaryVO.builder()
                    .summaryId(summary.getId())
                    .modelId(summary.getModelId())
                    .plannedRevenueAmount(summary.getPlannedRevenueAmount())
                    .confirmedRevenueAmount(summary.getConfirmedRevenueAmount())
                    .createdAt(summary.getCreatedAt())
                    .createdBy(summary.getCreatedBy())
                    .updatedAt(summary.getUpdatedAt())
                    .updatedBy(summary.getUpdatedBy())
                    .build();
            
            log.info("成功编辑型号节点，nodeId: {}, 新汇总金额: {}", 
                    editDTO.getId(), summary.getPlannedRevenueAmount());
            
            return CommonResponse.success(result);
            
        } catch (Exception e) {
            log.error("编辑型号节点失败，nodeId: {}", editDTO.getId(), e);
            return CommonResponse.error("编辑型号节点失败：" + e.getMessage());
        }
    }

    /**
     * 删除单个型号节点
     *
     * @param nodeId 关联表ID
     * @return 操作结果
     */
    @DeleteMapping("/deleteNode/{nodeId}")
    @SatPermission(apiDesc = "删除单个型号节点")
    public CommonResponse<ModelNodeAmountSummaryVO> deleteModelNode(@PathVariable Long nodeId) {
        log.info("开始删除型号节点，nodeId: {}", nodeId);
        
        try {
            // 获取当前登录用户ID
            Long loginUserId = SpaceFusionStpUtil.getLoginId();
            
            // 1. 删除节点（返回被删除节点的型号ID）
            Long modelId = modelNodesService.deleteModelNode(nodeId, loginUserId);
            
            // 2. 重新计算并更新汇总金额
            BModelSummary summary = modelSummaryService.calculateAndUpdatePlannedRevenue(modelId, loginUserId);
            
            // 3. 构建返回结果
            ModelNodeAmountSummaryVO result = ModelNodeAmountSummaryVO.builder()
                    .summaryId(summary.getId())
                    .modelId(summary.getModelId())
                    .plannedRevenueAmount(summary.getPlannedRevenueAmount())
                    .confirmedRevenueAmount(summary.getConfirmedRevenueAmount())
                    .createdAt(summary.getCreatedAt())
                    .createdBy(summary.getCreatedBy())
                    .updatedAt(summary.getUpdatedAt())
                    .updatedBy(summary.getUpdatedBy())
                    .build();
            
            log.info("成功删除型号节点，nodeId: {}, 新汇总金额: {}", 
                    nodeId, summary.getPlannedRevenueAmount());
            return CommonResponse.success(result);
        } catch (Exception e) {
            log.error("删除型号节点失败，nodeId: {}", nodeId, e);
            return CommonResponse.error("删除型号节点失败：" + e.getMessage());
        }
    }
   
}