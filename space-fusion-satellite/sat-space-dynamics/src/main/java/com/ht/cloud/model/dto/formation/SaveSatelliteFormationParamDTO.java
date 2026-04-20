package com.ht.cloud.model.dto.formation;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BSatelliteFormationParam;
import com.ht.cloud.model.enums.SatelliteFormationParamTypeEnum;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.EntityValidateUtil;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 卫星相对参数 保存/更新 DTO
 * id 为空为新增，id 不为空为更新
 * 当 type 为 JSON 类型时，valueJson 必填且须为合法 JSON；否则 value 必填
 */
@Data
@NoArgsConstructor
public class SaveSatelliteFormationParamDTO {

    /**
     * 主键ID，更新时必传
     */
    private Long id;

    /**
     * 目标卫星ID
     */
    @NotNull(message = "目标卫星ID不能为空")
    private Long satelliteId;

    /**
     * 参考卫星ID
     */
    private Long refSatelliteId;

    /**
     * 参数值（非 JSON 类型时必填）
     */
    private BigDecimal value;

    /**
     * 配置项（JSON 类型时必填且须为合法 JSON 串）
     */
    private String valueJson;

    /**
     * 类型：0-相对相位，1-相对升交点赤经，2-构型基础参数
     */
    @NotNull(message = "类型不能为空")
    private SatelliteFormationParamTypeEnum type;

    /**
     * 转换为实体。校验规则：type 为 JSON 类型时 valueJson 必填且须为合法 JSON，否则 value 必填
     */
    public BSatelliteFormationParam toEntity() {
        if (ObjectUtil.isNotNull(type.getJsonCls())) {
            if (StrUtil.isBlank(valueJson)) {
                throw new InvalidParamException("类型为 JSON 时，valueJson 必须填写");
            }
            Object t =  JacksonUtil.parseObject(valueJson, type.getJsonCls());
            EntityValidateUtil.valid(t);
        }
        BSatelliteFormationParam entity = new BSatelliteFormationParam();
        entity.setId(id);
        entity.setSatelliteId(satelliteId);
        entity.setRefSatelliteId(refSatelliteId);
        entity.setValue(value);
        entity.setValueJson(valueJson);
        entity.setType(type);
        return entity;
    }
}
