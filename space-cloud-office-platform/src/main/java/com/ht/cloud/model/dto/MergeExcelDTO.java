package com.ht.cloud.model.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MergeExcelDTO {

    int firstRow;
    int lastRow;
    int firstColumn;
    int lastColumn;
    Object content;

}
