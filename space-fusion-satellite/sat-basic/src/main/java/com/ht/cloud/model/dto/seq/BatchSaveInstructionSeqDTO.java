package com.ht.cloud.model.dto.seq;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.ins.InstructionSeqGroupDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@Schema(description = "批量保存指令序列请求参数")
public class BatchSaveInstructionSeqDTO extends QuerySatelliteDTO {
    /**
     * 指令内容
     */
    @NotEmpty(message = "指令序列不能为空")
    @Schema(description = "指令序列分组列表", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<InstructionSeqGroupDTO> dataList;

    @NotBlank(message = "签名不能为空")
    @Schema(description = "签名密钥", requiredMode = Schema.RequiredMode.REQUIRED)
    private String signKey;

    public BatchSaveInstructionSeqDTO(Long satelliteId) {
        setSatelliteId(satelliteId);
        this.dataList = new ArrayList<>();
    }

}
