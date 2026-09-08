package com.ht.cloud.model.vo;

import com.ht.cloud.model.entity.BInstructionTemplate;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description: 指令模板生成所用入参对象
 * @author: JiachengLai
 * @create: 2021-12-16
 **/

@Data
@Schema(description = "指令模板生成入参")
public class InstructionTemplateParamVO {

    /**
     * 卫星ID
     */
    @Schema(description = "卫星ID")
    private Long satelliteId;

    /**
     * 指令模板id（与指令模板内容二选一）
     */
    @Schema(description = "指令模板ID（与指令模板内容二选一）")
    private Long templateId;

    /**
     * 指令模板对象（与指令模板id二选一）
     */
    @Schema(description = "指令模板对象（与指令模板ID二选一）")
    private BInstructionTemplate instructionTemplate;

    /**
     * 开始时间
     */
    @Schema(description = "开始时间")
    private String startTime;

    /**
     * 结束时间
     */
    @Schema(description = "结束时间")
    private String endTime;

    /**
     * 用户输入/选择项
     */
    @Schema(description = "用户输入/选择项映射")
    private Map<Long, String> idSelectedOptionMap;

}
