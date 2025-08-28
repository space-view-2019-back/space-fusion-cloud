package com.sf.basic.model.vo.user;

import cn.hutool.core.date.LocalDateTimeUtil;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.Period;

@Data
@NoArgsConstructor
public class IdCardInfoVo {
    /**
     *  性别
     */
    private String gender;

    /**
     *  出生日期
     */
    private LocalDate birthday;

    /**
     *  年龄
     */
    private int age;


    public static IdCardInfoVo parse(String idCard) {
        if (idCard == null || (idCard.length() != 18 && idCard.length() != 15)) {
            return null;
        }
        IdCardInfoVo info = new IdCardInfoVo();
        String birthStr;
        int genderCode;
        if (idCard.length() == 18) {
            birthStr = idCard.substring(6, 14); // YYYYMMDD
            genderCode = Character.getNumericValue(idCard.charAt(16));
        } else { // 15位老身份证
            birthStr = "19" + idCard.substring(6, 12); // YYMMDD → YYYYMMDD
            genderCode = Character.getNumericValue(idCard.charAt(14));
        }
        // 解析出生日期
        info.setBirthday(LocalDateTimeUtil.parseDate(birthStr,"yyyyMMdd"));
        // 计算年龄
        int age = Period.between(info.getBirthday(), LocalDate.now()).getYears();
        info.setAge(age);

        // 解析性别（奇数男性，偶数女性）
        info.setGender(genderCode % 2 == 0 ? "女" : "男");
        return info;
    }
}
