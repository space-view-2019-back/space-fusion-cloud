package com.sf.suite.config;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class RollbackData {

    /**
     * 序号
     */
    private Integer idx;

    private ReplaceData replaceData;

    public RollbackData(Integer idx) {
        this.idx = idx;
    }
}

