package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户状态Enum
 */
@Getter
@AllArgsConstructor
public enum UserCertificateTypeEnum {

    /**
     * 单身证明
     */
    SINGLE_CERTIFICATE(1, "单身证明"),

    /**
     * 准生证
     */
    BIRTH_PERMIT(2, "准生证"),

    /**
     * 出生证
     */
    BIRTH_CERTIFICATE(3, "出生证"),

    /**
     * 独生子女父母光荣证
     */
    ONLY_CHILD_PARENTS_CERTIFICATE(4, "独生子女父母光荣证"),

    /**
     * 预防接种证
     */
    VACCINATION_CERTIFICATE(5, "预防接种证"),

    /**
     * 节育证
     */
    FAMILY_PLANNING_CERTIFICATE(6, "节育证"),

    /**
     * 火化证和安葬证
     */
    CREMATION_AND_BURIAL_CERTIFICATE(7, "火化证和安葬证"),

    /**
     * 养老保险证
     */
    PENSION_INSURANCE_CERTIFICATE(8, "养老保险证"),

    /**
     * 毕业证
     */
    GRADUATION_CERTIFICATE(9, "毕业证"),

    /**
     * 学位证
     */
    DEGREE_CERTIFICATE(10, "学位证"),

    /**
     * 居民身份证
     */
    RESIDENT_ID_CARD(11, "居民身份证"),

    /**
     * 居住证
     */
    RESIDENCE_PERMIT(12, "居住证"),

    /**
     * 签证
     */
    VISA(13, "签证"),

    /**
     * 护照
     */
    PASSPORT(14, "护照"),

    /**
     * 户口本
     */
    HOUSEHOLD_REGISTER(15, "户口本"),

    /**
     * 党员证
     */
    PARTY_MEMBER_CERTIFICATE(16, "党员证"),

    /**
     * 团员证
     */
    YOUTH_LEAGUE_MEMBER_CERTIFICATE(17, "团员证"),

    /**
     * 军人证
     */
    MILITARY_ID_CARD(18, "军人证"),

    /**
     * 港澳通行证
     */
    HK_MACAU_PASS(19, "港澳通行证"),

    /**
     * 从业资格证
     */
    PROFESSIONAL_QUALIFICATION_CERTIFICATE(20, "从业资格证"),

    /**
     * 汽车驾驶证
     */
    DRIVER_LICENSE(21, "汽车驾驶证"),

    /**
     * 国有土地使用证
     */
    STATE_OWNED_LAND_USE_CERTIFICATE(22, "国有土地使用证"),

    /**
     * 行驶证
     */
    VEHICLE_REGISTRATION_CERTIFICATE(23, "行驶证"),

    /**
     * 养路费证
     */
    ROAD_MAINTENANCE_FEE_CERTIFICATE(24, "养路费证"),

    /**
     * 营运证
     */
    OPERATING_LICENSE(25, "营运证"),

    /**
     * 营业执照
     */
    BUSINESS_LICENSE(26, "营业执照"),

    /**
     * 经营许可证
     */
    OPERATING_PERMIT(27, "经营许可证"),

    /**
     * 税务登记证
     */
    TAX_REGISTRATION_CERTIFICATE(28, "税务登记证"),

    /**
     * 卫生许可证
     */
    HEALTH_PERMIT(29, "卫生许可证"),

    /**
     * 消防许可证
     */
    FIRE_SAFETY_PERMIT(30, "消防许可证"),

    /**
     * 结婚证
     */
    MARRIAGE_CERTIFICATE(31, "结婚证"),

    /**
     * 涉外婚姻证明
     */
    INTERNATIONAL_MARRIAGE_CERTIFICATE(32, "涉外婚姻证明"),

    /**
     * 离婚证
     */
    DIVORCE_CERTIFICATE(33, "离婚证")

    ;

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static UserCertificateTypeEnum getEnumByType(Integer type) {
        UserCertificateTypeEnum[] enums = UserCertificateTypeEnum.values();
        for (UserCertificateTypeEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public Integer getType() {
        return type;
    }

    /**
     * 根据中文描述获取枚举
     * @param desc 中文描述
     * @return 对应的枚举值
     */
    public static UserCertificateTypeEnum getEnumByDesc(String desc) {
        if (desc == null || desc.trim().isEmpty()) {
            return null;
        }
        UserCertificateTypeEnum[] enums = UserCertificateTypeEnum.values();
        for (UserCertificateTypeEnum temp : enums) {
            if (temp.getDesc().equals(desc.trim())) {
                return temp;
            }
        }
        return null;
    }
}
