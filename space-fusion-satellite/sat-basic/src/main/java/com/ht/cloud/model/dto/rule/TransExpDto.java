package com.ht.cloud.model.dto.rule;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransExpDto extends QuerySatelliteDTO {


    @NotBlank(message = "表达式必填")
    private String exp;

}
