package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.InstructionStageTypeEnum;
import lombok.Data;

import java.io.Serializable;
import java.util.LinkedList;
import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2021-03-24
 */
@Data
public class BInstructionRule implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键int8-雪花算法
     */
    @TableId(type = IdType.ASSIGN_UUID)
    private Long id;

    /**
     * b_param表id
     */
    private Long paramId;

    /**
     * 判读规则
     * 1 - 阈值
     * 2 - 状态(rule_desc中存正常值)
     * 3 - 状态(rule_desc中存异常值)
     * 4 - 随时间不变
     * 5 - 随时间递减
     * 6 - 随时间递增
     * 7 - 关联计算
     * 8 - 模加
     */
    private Integer ruleType;

    /**
     * 判读描述
     * 描述值为rule_type字段
     */
    private String ruleDesc;

    /**
     * b_instruction表id
     */
    private Long associatedInstructionId;

    /**
     * 关键规则id
     */
    private String associatedRuleId;


    /**
     * 1-前判 2-后判 3-公共前判 4-公共后判
     */
    private InstructionStageTypeEnum stageType;

    /**
     * 排序，越小越在前面
     */
    private Integer sort = 1;

    /**
     * 预期计算结果  false true
     */
    private Boolean expectResult;

    /**
     * 指令类型 1-直接指令 2-间接指令 3-程控指令块 4-程控数据块 ,参考：InstructionTypeEnum
     */
    private Integer instructionType;

    /**
     * 卫星id
     */
    private Long satelliteId;

    @TableField(exist = false)
    private LinkedList<BInstructionRule> assInsList;

    @TableField(exist = false)
    private List<Long> paramIdList;

    /**
     * t-启用 f-禁用
     */
    private Boolean status;

    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;
        if (obj == null)
            return false;
        if (getClass() != obj.getClass())
            return false;
        BInstructionRule other = (BInstructionRule) obj;
        if (id == null) {
            if (other.id != null)
                return false;
        } else if (!id.equals(other.id))
            return false;
        return true;
    }

    @Override
    public int hashCode() {
        final int prime = 31;
        int result = 1;
        result = prime * result + ((id == null) ? 0 : id.hashCode());
        return result;
    }

}
