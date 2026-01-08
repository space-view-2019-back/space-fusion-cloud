package com.ht.cloud.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "指令列表视图对象")
@Data
@NoArgsConstructor
public class InstructionListVo {

    /**
     * 参数code
     */
    @Schema(description = "指令代号")
    private String code;

    /**
     * 参数name
     */
    @Schema(description = "指令名称")
    private String name;

    /**
     * 指令内容
     */
    @Schema(description = "指令内容")
    private String content;

    /**
     * 指令类型
     */
    @Schema(description = "指令类型")
    private String category;

}
