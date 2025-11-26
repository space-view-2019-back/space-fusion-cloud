package com.ht.cloud.model.vo.redis;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AitBatchParamVO {

    private String starCode;

    private List<AitParamVO> batchData;

}
