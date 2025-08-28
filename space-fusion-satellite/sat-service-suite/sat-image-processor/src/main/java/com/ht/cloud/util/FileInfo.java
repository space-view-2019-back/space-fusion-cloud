package com.ht.cloud.util;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
public class FileInfo {

    private BigDecimal lastTime = new BigDecimal(0);

    private Integer fileIndex = 0;

    private String folder;
}
