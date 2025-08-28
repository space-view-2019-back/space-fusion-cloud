package com.ht.cloud.model.dto.ship;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@Data
@NoArgsConstructor
public class QueryShipAreaDto {

    /**
     * 区域
     */
    private String geom;

    /** 船只相关的筛选条件  **/

    /**
     * 船只长度-开始
     */
    private Integer slStart;

    /**
     * 船只长度-结束
     */
    private Integer slEnd;

    /**
     * 船只状态 停靠传 true
     * NavigationStatus.Moored
     */
    private Boolean moored;

    /**
     * 目的地
     */
    private String dest;

    /**
     * 船只类型列表
     */
    private List<Integer> stList;

    /**
     * 左下
     */
    private List<Double> ldPoint;

    /**
     * 右上
     */
    private List<Double> ruPoint;

    /**
     * 层级
     */
    @NotNull
    @Min(value = 2)
    @Max(value = 18)
    private Integer zoom;

    private Integer randPoint;

}
