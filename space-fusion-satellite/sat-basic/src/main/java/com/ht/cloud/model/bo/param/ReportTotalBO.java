package com.ht.cloud.model.bo.param;

import com.ht.cloud.model.enums.ReportPermissionTypeEnum;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class ReportTotalBO implements Serializable {


    @NotNull(message = "查询条件必填")
    private ReportQueryBO queryInfo;


    private List<List<ReportTotalDetailBO>> totalDetailList;

    /**
     * 专业组
     */
    @NotNull(message = "专业组必填")
    private Long roleGroup;

    /**
     * 报表名称
     */
    @NotBlank(message = "报表名称必填")
    private String reportName;


    /**
     * 权限类型
     */
    @NotNull(message = "权限类型必填")
    private ReportPermissionTypeEnum permissionType;

    /**
     * 权限信息
     */
    private String permissionInfo;

    /**
     * 卫星ID
     */
    @NotNull(message = "卫星ID必填")
    private Long satelliteId;

    private Long id;

}
