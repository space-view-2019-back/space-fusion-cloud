package com.sf.biz.model.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * <p>
 * 合同节点逾期进展填报记录表
 * </p>
 * <p>
 * 每次填报写入一条记录，保存逾期原因、当期进展与目标完成计划；历史记录只追加不覆盖，便于追溯各期填报。
 * </p>
 *
 * @author Wh
 * @since 2026-12-18
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Accessors(chain = true)
@TableName("b_contract_node_progress")
public class BContractNodeProgress extends BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 合同节点ID
     */
    private Long contractNodeId;

    /**
     * 合同ID
     */
    private Long contractId;

    /**
     * 合同标的ID
     */
    private Long contractSubjectId;

    /**
     * 项目ID
     */
    private Long projectId;

    /**
     * 节点名称快照
     * <p>填报时的节点名称，便于历史记录留痕</p>
     */
    private String nodeName;

    /**
     * 计划时间快照
     * <p>填报时的节点计划时间，即逾期判定基准</p>
     */
    private LocalDate plannedDate;

    /**
     * 逾期原因
     */
    private String overdueReason;

    /**
     * 当期进展
     */
    private String currentProgress;

    /**
     * 目标完成计划
     * <p>文本描述，非具体完成时间</p>
     */
    private String targetPlan;

}
