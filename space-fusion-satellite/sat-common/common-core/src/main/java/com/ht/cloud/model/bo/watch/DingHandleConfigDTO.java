package com.ht.cloud.model.bo.watch;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DingHandleConfigDTO {


    /**
     * 是否启用
     */
    private boolean open;

    /**
     * 自定义消息，非必填
     */
    private String message;


    private List<Long> personList;

    public DingHandleConfigDTO(List<Long> personList) {
        this.personList = personList;
        this.open = true;
    }
}
