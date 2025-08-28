package com.ht.cloud.model.dto.ins;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BatchSaveInsDTO {


    @NotNull(message = "卫星ID不能为空")
    private Long satelliteId;

    /**
     * 指令内容
     */
    @NotEmpty(message = "指令分组不能为空")
    private List<ImportInsGroupExcelDTO> dataList;


    @NotBlank(message = "签名不能为空")
    private String signKey;

    public BatchSaveInsDTO(Long satelliteId) {
        this.satelliteId = satelliteId;
        this.dataList = new ArrayList<>();
    }
}
