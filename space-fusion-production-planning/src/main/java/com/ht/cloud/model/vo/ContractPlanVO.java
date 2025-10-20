package com.ht.cloud.model.vo;

import com.ht.cloud.model.entity.BFileHistory;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * 财务合同计划查询返回VO
 */
@Data
@NoArgsConstructor
public class ContractPlanVO {


    /**
     * ID
     */
    private Long id;

    /**
     * modelId
     */
    private Long modelId;

    /**
     * 计划内容
     */
    private String planContent;

    /**
     * 计划结束时间
     */
    private LocalDate endDate;

    /**
     * 完成时的结束时间
     */
    private LocalDate completeEndDate;

    /**
     * 责任人ID
     */
    private Long responsiblePersonId;

    /**
     * 责任人ID
     */
    private String responsiblePersonUser;

    /**
     * 附件列表
     */
    private List<String> fileHistoryList;
}
