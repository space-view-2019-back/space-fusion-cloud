package com.ht.cloud.model.vo.instruction;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class InstructionJudgeLogs {

    private String waterId;               // 业务流水号
    private Integer judgeType;               // 判读类型
    private String judgeResultDesc;               // 判读描述
    private Integer judgeResult;               // 判读描述
    private String starCode;               // 卫星ID

}
