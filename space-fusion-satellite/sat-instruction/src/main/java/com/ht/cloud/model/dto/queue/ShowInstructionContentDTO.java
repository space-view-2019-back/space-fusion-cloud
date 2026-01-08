package com.ht.cloud.model.dto.queue;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Schema(description = "显示指令内容请求参数")
@Data
@NoArgsConstructor
public class ShowInstructionContentDTO extends QuerySatelliteDTO {

    /**
     * 指令集合
     */
    @Schema(description = "指令ID列表", required = true)
    private List<Long> instructionIds;

}