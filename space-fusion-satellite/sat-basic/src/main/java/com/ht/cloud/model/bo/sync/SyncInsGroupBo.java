package com.ht.cloud.model.bo.sync;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class SyncInsGroupBo {

    /**
     * 指令分组代号
     */
    private String code;


    /**
     * 指令分组名称
     */
    private String name;

    /**
     * 需要同步的遥测参
     */
    private List<SyncInsBo> insList;

}
