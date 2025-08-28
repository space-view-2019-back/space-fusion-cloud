package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.model.enums.XmlFiledTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@XmlFiled("InputType")
public class InputType {

    @XmlFiled
    private String code;

    @XmlFiled
    private String name;

    @XmlFiled(value = "Signbit", type = XmlFiledTypeEnum.FILED)
    private String signbit;


    public InputType(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
