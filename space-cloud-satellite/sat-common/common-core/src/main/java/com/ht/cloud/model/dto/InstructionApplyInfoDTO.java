package com.ht.cloud.model.dto;

import com.ht.cloud.model.enums.ApplyStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InstructionApplyInfoDTO {

    private Long userId;

    private ApplyStatus status;

    private LocalDateTime applyTime;

    private String desc;

    public InstructionApplyInfoDTO(Long userId, ApplyStatus status) {
        this.userId = userId;
        this.status = status;
    }


    public void reset(ApplyStatus status) {
        this.status = status;
        applyTime = null;
        desc = null;
    }

}
