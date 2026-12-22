package com.sf.biz.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * 项目状态类型
 * <p>开拓项目 / 立项项目（在研）。决定是否可编制项目预算、默认立项审批链终审人与看板统计分类。</p>
 * <p>与「项目类型」（型号/单机产品销售/协外/预先研究/自主研发，见 {@link ProjectCodeRule}）不是同一维度：
 * 本枚举回答「项目处在哪个阶段」，「项目类型」回答「按哪套编号规则生成项目代号」。</p>
 * <p><b>类型语义</b>：在研项目不是独立实体，而是在开拓项目记录上追加合同/成本/利润等扩展字段
 * （同一张 {@code b_projects} 表）；故「在研」与「市场开拓」是同一枚举的两个取值，
 * 不需要额外的类型字段。</p>
 */
@Getter
@AllArgsConstructor
public enum ProjectTypeEnum {

    /**
     * 开拓项目：不做项目预算，默认市场部负责人终审
     */
    DEVELOPMENT(1, "市场开拓", List.of("开拓", "市场开拓")),

    /**
     * 立项项目（在研）：支持全周期项目预算，默认公司领导终审
     */
    ESTABLISHED(2, "签约转化", List.of("在研", "立项", "签约转化"));

    /**
     * 数据库存储值
     */
    @JsonValue
    @EnumValue
    private final Integer code;

    /**
     * 中文名称（项目状态类型）
     */
    private final String label;

    /**
     * 业务侧可能使用的别名
     * <p>导入模板、前端表单可能填「在研」「立项」等写法，按别名一并识别。</p>
     */
    private final List<String> aliases;

    @JsonCreator
    public static ProjectTypeEnum fromValue(Integer code) {
        for (ProjectTypeEnum type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }

    /**
     * 按文本解析项目状态类型
     * <p>识别顺序：标识（1/2）→ 标准名称 → 别名精确匹配 → 别名包含匹配。</p>
     *
     * @param text 标识或中文名
     * @return 项目状态类型，未匹配返回 null
     */
    public static ProjectTypeEnum fromLabel(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String value = text.trim();
        // 标识
        for (ProjectTypeEnum type : values()) {
            if (String.valueOf(type.code).equals(value)) {
                return type;
            }
        }
        // 标准名称与别名精确匹配
        for (ProjectTypeEnum type : values()) {
            if (type.label.equals(value)) {
                return type;
            }
            for (String alias : type.aliases) {
                if (alias.equals(value)) {
                    return type;
                }
            }
        }
        // 别名包含匹配
        for (ProjectTypeEnum type : values()) {
            for (String alias : type.aliases) {
                if (value.contains(alias)) {
                    return type;
                }
            }
        }
        return null;
    }
}
