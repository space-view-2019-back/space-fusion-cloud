package com.ht.cloud.model.vo;

import com.ht.cloud.model.enums.InsJudgeStatusEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class InstructionMessageDetailVo {

    /**
     * 主键-int8雪花算法
     */
    protected Long id;

    /**
     * 指令描述
     */
    protected String description;

    /**
     * 判据状态，详情查看 InsJudgeStatusEnum
     */
    protected InsJudgeStatusEnum judgeStatus;

    public InstructionMessageDetailVo(Long id, String description, InsJudgeStatusEnum judgeStatus) {
        this(id, description);
        this.judgeStatus = judgeStatus;
    }

    public InstructionMessageDetailVo(Long id,  InsJudgeStatusEnum judgeStatus) {
        this.id = id;
        this.judgeStatus = judgeStatus;
    }

    public InstructionMessageDetailVo(Long id, String description) {
        super();
        this.id = id;
        this.description = description;
    }

    public InstructionMessageDetailVo(Long id) {
        this.id = id;
        this.judgeStatus = InsJudgeStatusEnum.WAIT;
    }

}