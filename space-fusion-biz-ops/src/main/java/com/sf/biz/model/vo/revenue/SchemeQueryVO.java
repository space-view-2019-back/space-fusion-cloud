package com.sf.biz.model.vo.revenue;

import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.entity.RRevenueSchemeNode;
import com.sf.core.model.enums.SfProcessStatusEnum;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 合同创建DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchemeQueryVO {

    /**
     * ID
     */
    private Long id;

    /**
     * 计划名称
     */
    private String schemeName;

    /**
     * 计划开始时间
     */
    private LocalDate schemeStartDate;

    /**
     * 计划完成时间
     */
    private LocalDate schemeEndDate;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 最后更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 最后更新人
     */
    private Long updatedBy;

    /**
     * 项目IDS
     */
    private Long projectId;


    /**
     * 项目IDS
     */
    private String projectName;


    /**
     * 版本ID
     */
    private Long versionId;

    /**
     * 请求ID
     */
    private Long requestId;

    /**
     * 流程ID
     */
    private Long processId;


    /**
     * 审批状态
     */
    private SfProcessStatusEnum processStatus;

    /**
     * 流程锁定
     */
    private boolean processLock;

    /**
     * 节点列表
     */
    private List<SchemeNodeVo> contractNodes;


    /**
     * 合同节点创建DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SchemeNodeVo {

        @NotNull
        private Long id;

        /**
         * 节点ID
         */
        @NotNull
        private Long nodeId;

        /**
         * 节点名称
         */
        @NotNull
        private BigDecimal nodeAmount;

        /**
         * 节点名称
         */
        private String nodeName;

        /**
         * 计划时间
         */
        @NotNull(message = "计划时间不能为空")
        @JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate plannedDate;

        /**
         * 完成时的结束时间
         */
        private LocalDate completeEndDate;

        /**
         * 责任人
         */
        @NotEmpty
        private String responsiblePersonUser;

        /**
         * 责任人ID
         */
        @NotNull
        private Long responsiblePersonId;

        /**
         * 附件列表
         */
        private List<String> fileHistoryList;

        /**
         * 版本ID
         */
        private Long versionId;


        /**
         * 最后更新时间
         */
        private LocalDateTime updatedAt;

    }

    public static SchemeNodeVo makeNodeVo(RRevenueSchemeNode revenueSchemeNode) {
        SchemeNodeVo vo = new SchemeNodeVo();
        vo.setNodeAmount(revenueSchemeNode.getNodeAmount());
        vo.setResponsiblePersonUser(revenueSchemeNode.getResponsiblePersonUser());
        vo.setResponsiblePersonId(revenueSchemeNode.getResponsiblePersonId());
        vo.setNodeId(revenueSchemeNode.getNodeId());
        vo.setNodeName(revenueSchemeNode.getPlanContent());
        vo.setCompleteEndDate(revenueSchemeNode.getCompleteEndDate());
        vo.setPlannedDate(revenueSchemeNode.getEndDate());
        vo.setId(revenueSchemeNode.getId());
        vo.setFileHistoryList(JacksonUtil.jsonToList(revenueSchemeNode.getFileHistoryList(), String.class));
        revenueSchemeNode.setUpdatedAt(ObjectUtil.isNotEmpty(revenueSchemeNode.getUpdatedAt()) ? revenueSchemeNode.getUpdatedAt():revenueSchemeNode.getCreatedAt());
        vo.setVersionId(revenueSchemeNode.getVersionId());
        return vo;
    }

}
