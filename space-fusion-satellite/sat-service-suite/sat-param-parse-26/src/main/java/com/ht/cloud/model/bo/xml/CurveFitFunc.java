package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.model.enums.XmlFiledTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@XmlFiled("TmFunc")
@EqualsAndHashCode(callSuper = true)
public class CurveFitFunc extends TmFunc {

    @XmlFiled(value = "拟合系数数组", type = XmlFiledTypeEnum.FILED)
    private String value;

    public CurveFitFunc(String name, String code, String value) {
        super(name, code);
        this.value = value;
    }
}
