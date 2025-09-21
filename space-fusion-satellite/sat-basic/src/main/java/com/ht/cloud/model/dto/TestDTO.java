package com.ht.cloud.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TestDTO extends QuerySatelliteDTO {

    /**
     * 卫星ID
     */

    @NotNull(message = "卫星ID必传")
    private Long pppID;


    public static void main(String[] args) {
        TestDTO testDTO = new TestDTO();
        testDTO.setPppID(1L);

    }

}
