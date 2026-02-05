package com.ht.cloud.model.dto.auth;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class AuthSortChangeDto extends QuerySatelliteDTO {

    /**
     * id
     */
    @NotNull
    private Long id;

    /**
     * 移动后ID的顺序
     */
    @NotEmpty
    private List<Long> refIds;

}
