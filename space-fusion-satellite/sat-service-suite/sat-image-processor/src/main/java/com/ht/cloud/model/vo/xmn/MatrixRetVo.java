package com.ht.cloud.model.vo.xmn;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MatrixRetVo {

    List<BigDecimal[]> ret;

    List<BigDecimal> ret2;
}
