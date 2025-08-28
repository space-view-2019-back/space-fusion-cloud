package com.ht.cloud.model.vo.ef;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ht.cloud.model.entity.BInstructionTemplate;
import com.ht.cloud.model.enums.InstructionTemplateType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class EfInsTempVo {


    /**
     * 指令模板ID
     */
    @NotNull
    private Long templateId;

    /**
     * 模板名称
     */
    private String templateName;

    /**
     * 类型
     */
    private InstructionTemplateType type;

    @JsonIgnore
    private Long satelliteId;

    /**
     * 模板详情
     */
    private List<EfBlockCategoryVo> templateDetailList;


    public EfInsTempVo(Long satelliteId, Long templateId, String templateName, InstructionTemplateType type) {
        this.templateId = templateId;
        this.satelliteId = satelliteId;
        this.templateName = templateName;
        this.type = type;
        this.templateDetailList = new ArrayList<>();
    }

    public static EfInsTempVo makeVo(BInstructionTemplate instructionTemplate) {
        return new EfInsTempVo(instructionTemplate.getSatelliteId(), instructionTemplate.getId(), instructionTemplate.getName(), instructionTemplate.getType());
    }

}