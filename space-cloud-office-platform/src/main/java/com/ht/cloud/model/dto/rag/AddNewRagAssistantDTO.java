package com.ht.cloud.model.dto.rag;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class AddNewRagAssistantDTO {
    private String name;
    private Long userId;
}
