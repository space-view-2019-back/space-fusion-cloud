package com.sf.basic.model.dto.user;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FixResourceCodeDto {

    private String menuName;
    private String menuUrl;
    private Long resourceId;
    private String resourceCode;

}
