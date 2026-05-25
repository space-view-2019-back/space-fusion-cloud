package com.ht.cloud.model.bo.sync;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SyncInsBo {

    /**
     * 指令代号
     */
    private String code;

    /**
     * 指令名称
     */
    private String name;


    /**
     * 指令内容
     */
    private String content;

}
