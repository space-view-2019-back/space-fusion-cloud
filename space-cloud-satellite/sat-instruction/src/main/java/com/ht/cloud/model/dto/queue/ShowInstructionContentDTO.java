package com.ht.cloud.model.dto.queue;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class ShowInstructionContentDTO extends QuerySatelliteDTO {

    /**
     * 指令集合
     */
    private List<Long> instructionIds;

}