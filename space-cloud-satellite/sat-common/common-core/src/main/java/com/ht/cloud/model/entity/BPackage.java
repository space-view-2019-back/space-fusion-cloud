package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.ht.cloud.model.enums.TelemetryCategoryTypeEnum;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2020-07-01
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BPackage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键-雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 星上包代号
     */
    private String pkgFlag;

    /**
     * 子包标识
     */
    private String subFlag;

    /**
     * 包长
     */
    private Integer pkgLen;

    /**
     * 包描述
     */
    private String pkgDesc;

    /**
     * 更新周期(毫秒)
     */
    private Integer updateTime;

    /**
     * 程序所用包代号
     */
    private String pkgCode;

    /**
     * b_satellite表id
     */
    private Long satelliteId;

    /**
     * AIT标识
     */
    private boolean aitFlag;

    /**
     * 归类类型（1：遥测；2：数传；3：自定义；）
     */
    private TelemetryCategoryTypeEnum categoryType;

    @TableField(exist = false)
    private int sort = 0;

    @TableField(exist = false)
    private String tempPackageName;

    /**
     * 将RUserSubscribeGroup对象转换为BPackage对象
     */
    public static BPackage convertRUserSubscribeGroup(RUserSubscribeGroup ety) {
        BPackage pkg = new BPackage();
        pkg.setId(ety.getId());
        pkg.setPkgCode(ety.getGroupName());
        pkg.setPkgDesc("");
        pkg.setSatelliteId(ety.getSatelliteId());
        pkg.setTempPackageName(pkg.getId().toString());
        pkg.setSort(2);
        return pkg;
    }


    public String showCode() {
        if (StrUtil.isEmpty(pkgDesc)) {
            return pkgCode;
        } else if (pkgDesc.contains("_")) {
            return pkgCode + pkgDesc;
        }
        return pkgCode + "_" + pkgDesc;
    }
}