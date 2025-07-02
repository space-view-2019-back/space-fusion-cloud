package com.sf.core.model.bo.file;

import lombok.Data;

import java.util.Map;

@Data
public class PushFileCfg {

    /**
     * 存储路径
     */
    private Map<String,String> storagePathMap;


}
