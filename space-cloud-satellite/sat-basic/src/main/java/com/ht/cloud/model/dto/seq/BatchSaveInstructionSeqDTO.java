package com.ht.cloud.model.dto.seq;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.ins.InstructionSeqGroupDTO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class BatchSaveInstructionSeqDTO extends QuerySatelliteDTO {
    /**
     * 指令内容
     */
    @NotEmpty(message = "指令序列不能为空")
    private List<InstructionSeqGroupDTO> dataList;

    @NotBlank(message = "签名不能为空")
    private String signKey;

    public BatchSaveInstructionSeqDTO(Long satelliteId) {
        setSatelliteId(satelliteId);
        this.dataList = new ArrayList<>();
    }

}
