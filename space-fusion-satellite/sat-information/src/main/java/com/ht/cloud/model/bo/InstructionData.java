package com.ht.cloud.model.bo;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class InstructionData {

    private String bitMark;

    private String sendData;

    public InstructionData(String bitMark) {
        super();
        this.bitMark = bitMark;
    }

}