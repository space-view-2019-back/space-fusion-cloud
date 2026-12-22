package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * 项目分类
 * <p>项目所属产品线分类：整星/平台、单机产品/软件、地面设备/服务。</p>
 * <p>与 {@link ProjectCodeRule}（项目类型：型号/单机产品销售/协外/预先研究/自主研发，决定项目代号生成规则）
 * 是两个独立维度：前者回答「卖的是什么」，后者回答「按哪套编号规则生成项目代号」。</p>
 *
 * @author Wh
 * @since 2026-12-21
 */
@Getter
@AllArgsConstructor
public enum ProjectProductCategoryEnum {

    /**
     * 整星/平台
     */
    SATELLITE_PLATFORM(1, "整星/平台", List.of("整星", "平台")),

    /**
     * 单机产品/软件
     */
    SINGLE_PRODUCT_SOFTWARE(2, "单机产品/软件", List.of("单机产品", "软件")),

    /**
     * 地面设备/服务
     */
    GROUND_EQUIPMENT_SERVICE(3, "地面设备/服务", List.of("地面设备", "服务"));

    /**
     * 数据库存储值 / 前端传入的标识
     */
    @JsonValue
    @EnumValue
    private final Integer code;

    /**
     * 项目分类中文名
     */
    private final String label;

    /**
     * 业务侧可能使用的别名
     * <p>导入模板、前端表单可能只填「整星」「软件」等简写，按别名一并识别。</p>
     */
    private final List<String> aliases;

    /**
     * 解析前端传入的标识
     *
     * @param code 标识
     * @return 项目分类，未匹配返回 null
     */
    public static ProjectProductCategoryEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (ProjectProductCategoryEnum category : values()) {
            if (category.code.equals(code)) {
                return category;
            }
        }
        return null;
    }

    /**
     * 解析前端传入值：支持标识（数字）与项目分类中文名/别名
     *
     * @param value 标识或中文名
     * @return 项目分类，未匹配返回 null
     */
    @JsonCreator
    public static ProjectProductCategoryEnum fromValue(String value) {
        if (value == null) {
            return null;
        }
        String text = value.trim();
        // 优先按标识解析
        try {
            ProjectProductCategoryEnum category = of(Integer.valueOf(text));
            if (category != null) {
                return category;
            }
        } catch (NumberFormatException ignored) {
            // 非数字，继续按中文名/别名解析
        }
        for (ProjectProductCategoryEnum category : values()) {
            if (category.label.equals(text)) {
                return category;
            }
            for (String alias : category.aliases) {
                if (alias.equals(text)) {
                    return category;
                }
            }
        }
        return null;
    }
}
