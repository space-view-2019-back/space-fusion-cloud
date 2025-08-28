package com.ht.cloud.model.vo.ins;


import com.ht.cloud.model.enums.InstructionTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InstructionCoreDataVo {

    /**
     * 参数code
     */
    private String code;

    /**
     * 星上代号
     */
    private String fileCode;

    /**
     * 参数name
     */
    private String name;

    /**
     * 指令类型 1-直接指令 2-间接指令 3-程控指令块 4-程控数据块 ,参考：InstructionTypeEnum
     */
    private InstructionTypeEnum type;

    /**
     * 指令内容
     */
    private String content;

    /**
     * 分组ID
     */
    private Long groupId;

}
