package com.wfms.dto.process;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotEmpty;
import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BatchProcessNodeDataDTO {

    /**
     * 子节点
     */
    @NotEmpty(message = "节点列表")
    private List<ProcessNodeDataDTO> processNodeList = new ArrayList<>();
}
