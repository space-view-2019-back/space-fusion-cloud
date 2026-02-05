package com.sf.basic.model.dto.team;

import com.sf.basic.model.dto.permission.AuthPermissionDTO;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PermissionChangeDTO {


    /**
     * 添加列表
     */
    private List<AuthPermissionDTO> addList = new ArrayList<>();
}
