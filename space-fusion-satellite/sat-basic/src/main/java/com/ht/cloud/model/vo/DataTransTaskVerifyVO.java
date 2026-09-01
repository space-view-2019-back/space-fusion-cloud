package com.ht.cloud.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 数传圈次核对结果
 */
@Data
public class DataTransTaskVerifyVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Excel 总记录数
     */
    private Integer excelTotal;

    /**
     * 数据库总记录数
     */
    private Integer dbTotal;

    /**
     * 各卫星记录统计
     */
    private List<SatelliteStat> satelliteStats;

    /**
     * Excel 中未在数据库找到的记录
     */
    private List<String> notFoundRecords;

    /**
     * 数据库中的额外记录（Excel 中不存在的）
     */
    private List<String> extraDbRecords;

    /**
     * 处理结果摘要（发送钉钉的内容）
     */
    private String summary;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SatelliteStat implements Serializable {

        private static final long serialVersionUID = 1L;

        /**
         * 卫星显示名称
         */
        private String satelliteName;

        /**
         * Excel 记录数
         */
        private Integer excelCount;

        /**
         * 数据库记录数
         */
        private Integer dbCount;
    }
}
