package com.sf.api.dto.basic;

import com.ht.cloud.model.enums.SatelliteExtTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 卫星扩展配置传输 DTO（供 sat-basic 对外暴露给其它服务使用）。
 *
 * @author Wh
 * @since 2026-07-17
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(callSuper = false)
public class SatelliteExtDTO {

    /**
     * 关联的卫星id
     */
    private Long satelliteId;

    /**
     * 扩展配置类型
     */
    private SatelliteExtTypeEnum type;

    /**
     * 扩展配置值(JSON 字符串)
     */
    private String valueJson;
}
