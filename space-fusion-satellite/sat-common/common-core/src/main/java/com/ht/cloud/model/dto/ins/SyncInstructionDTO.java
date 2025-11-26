package com.ht.cloud.model.dto.ins;

import com.ht.cloud.model.entity.BInstruction;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SyncInstructionDTO {

    @NotEmpty
    private List<BInstruction> instructionList;

}
