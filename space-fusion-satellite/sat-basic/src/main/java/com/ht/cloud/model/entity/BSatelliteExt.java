package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ht.cloud.model.enums.SatelliteExtTypeEnum;
import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

/**
 * <p>
 * 卫星扩展表
 * </p>
 * <p>
 * 不同卫星(型号)的扩展配置按 type 区分，同一 satellite_id + type 唯一。
 * value_json 为对应 type 的 JSON 字符串(text)，例如太敏安装矩阵 C_SENSOR(3x3)：
 * [[1,0,0],[0,-0.642787609686539,-0.766044443118978],[0,0.766044443118978,-0.642787609686539]]
 * </p>
 *
 * @author Wh
 * @since 2026-07-17
 */
@Getter
@Setter
@Accessors(chain = true)
@TableName("b_satellite_ext")
public class BSatelliteExt implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 关联的卫星id
     */
    private Long satelliteId;

    /**
     * 扩展配置类型
     */
    private SatelliteExtTypeEnum type;

    /**
     * 扩展配置值(JSON 字符串 text)
     */
    private String valueJson;

    /**
     * 描述
     */
    private String description;

    /**
     * 创建人
     */
    private Long createBy;

    /**
     * 创建时间
     */
    private LocalDateTime createAt;

    /**
     * 更新人
     */
    private Long updateBy;

    /**
     * 更新时间
     */
    private LocalDateTime updateAt;

    /**
     * 3x3 矩阵校验正则：形如 [[1,0,0],[0,-0.642787609686539,-0.766044443118978],[0,0.766044443118978,-0.642787609686539]]
     * 数字允许正负、整数或小数。
     */
    private static final String SUN_SENSOR_MATRIX_REGEX =
            "^\\[\\[\\s*(-?\\d+(?:\\.\\d+)?\\s*,){2}-?\\d+(?:\\.\\d+)?\\s*\\]"
                    + "(?:\\s*,\\s*\\[\\s*(-?\\d+(?:\\.\\d+)?\\s*,){2}-?\\d+(?:\\.\\d+)?\\s*\\]){2}\\s*\\]$";

    /**
     * 校验扩展配置值。
     * <p>
     * type=SUN_SENSOR_MATRIX 时，校验 valueJson 是否为 3x3 矩阵格式，
     * 例如 [[1,0,0],[0,-0.642787609686539,-0.766044443118978],[0,0.766044443118978,-0.642787609686539]]，
     * 数字允许正负、整数或小数。
     * </p>
     *
     * @return 校验失败返回错误信息；通过返回 null
     */
    public String validateValue() {
        if (type == SatelliteExtTypeEnum.SUN_SENSOR_MATRIX) {
            if (valueJson == null || valueJson.isBlank()) {
                return "valueJson不能为空";
            }
            if (!valueJson.matches(SUN_SENSOR_MATRIX_REGEX)) {
                return "type=SUN_SENSOR_MATRIX 时 valueJson 格式错误，应为3x3矩阵，"
                        + "例如 [[1,0,0],[0,-0.642787609686539,-0.766044443118978],[0,0.766044443118978,-0.642787609686539]]，"
                        + "数字允许正负、整数或小数";
            }
        }
        return null;
    }
}
