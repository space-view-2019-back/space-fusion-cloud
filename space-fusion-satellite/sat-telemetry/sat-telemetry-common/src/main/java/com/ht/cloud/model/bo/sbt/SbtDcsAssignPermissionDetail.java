package com.ht.cloud.model.bo.sbt;


import lombok.Data;

import java.util.HashMap;
import java.util.Map;

@Data
public class SbtDcsAssignPermissionDetail {

    private Map<String,Long> permissionDetail = new HashMap<>();

    public void putData(String paramName,Long paramId) {
        permissionDetail.put(paramName,paramId);
    }

}
