package com.sf.biz.model.dto.revenue;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.sf.biz.model.entity.RRevenueSchemeNode;
import com.sf.core.model.enums.DeleteFlagEnum;
import com.sf.core.model.vo.process.SfProcessNodeVo;
import com.sf.core.utils.JacksonUtil;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 合同创建DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchemeUpdateDTO {

    @NotNull
    private Long id;

    /**
     * 计划名称
     */
    @Size(max = 100, message = "计划名称"+"长度不能超过200字符")
    private String schemeName;

    /**
     * 计划开始时间
     */
    @NotNull(message = "计划开始时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate schemeStartDate;

    /**
     * 计划结束时间
     */
    @NotNull(message = "计划结束时间不能为空")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate schemeEndDate;

    /**

     * 合同节点列表
     */
    @Valid
    @NotNull(message = "合同节点列表不能为空")
    @Size(min = 1, message = "至少需要一个合同节点")
    private List<SchemeNodeUpdateDTO> contractNodes;

    /**
     * 项目ID
     */
    @NotNull
    private Long projectId;

    /**
     * 审批信息
     */
    @NotEmpty
    private List<SfProcessNodeVo> nodeVos;

    /**
     * 合同节点创建DTO
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SchemeNodeUpdateDTO {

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
        @NotBlank(message = "节点名称不能为空")
        @Size(max = 200, message = "节点名称长度不能超过200字符")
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

        public RRevenueSchemeNode transEty(Long mainId, Long loginId) {
            RRevenueSchemeNode node = new RRevenueSchemeNode();
            if(CollectionUtil.isEmpty(getFileHistoryList())){
                setFileHistoryList(new ArrayList<>());
            }
            node.setResponsiblePersonUser(getResponsiblePersonUser());
            node.setResponsiblePersonId(getResponsiblePersonId());
            node.setNodeAmount(getNodeAmount());
            node.setNodeId(getNodeId());
            node.setPlanContent(getNodeName());
            node.setCompleteEndDate(getCompleteEndDate());
            node.setEndDate(getPlannedDate());
            node.setDelFlag(DeleteFlagEnum.NORMAL);
            node.setId(getId());
            node.setFileHistoryList(JacksonUtil.toJsonString(getFileHistoryList()));
            node.setSchemeId(mainId);
            if(ObjectUtil.isNull(getId())){
                node.setCreatedAt(LocalDateTime.now());
                node.setCreatedBy(loginId);
            }else{
                node.setUpdatedAt(LocalDateTime.now());
                node.setUpdatedBy(loginId);
            }
            node.resetVersion();
            return node;
        }
    }
}
