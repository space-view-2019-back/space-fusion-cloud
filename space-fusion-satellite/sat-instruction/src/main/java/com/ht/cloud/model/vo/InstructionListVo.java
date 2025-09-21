package com.ht.cloud.model.vo;

import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
public class InstructionListVo {


    /**
     * 参数code
     */
    private String code;

    /**
     * 参数name
     */
    private String name;


    /**
     * 指令内容
     */
    private String content;


    /**
     * 指令类型
     */
    private String category;

}
