package com.sf.biz.model.vo.contract;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonGetter;
import com.fasterxml.jackson.annotation.JsonProperty;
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
     * 责任人
     */
    private String responsiblePersonUser;

    /**
     * 责任人ID
     */
    private Long responsiblePersonId;

    /**
     * 附件列表
     */
    private List<String> fileHistoryList;

}
