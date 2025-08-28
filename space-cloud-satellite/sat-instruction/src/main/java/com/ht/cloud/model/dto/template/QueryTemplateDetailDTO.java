package com.ht.cloud.model.dto.template;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.enums.InstructionTemplateType;
import lombok.Data;

@Data
public class QueryTemplateDetailDTO extends QuerySatelliteDTO {

    /**
     * 模板类型
     */
    private InstructionTemplateType templateType;

}