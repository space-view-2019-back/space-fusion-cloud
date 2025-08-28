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
public class LineTmFunc extends TmFunc {

    @XmlFiled(value = "比例系数k1", type = XmlFiledTypeEnum.FILED)
    private String lineK1;

    @XmlFiled(value = "偏移量b", type = XmlFiledTypeEnum.FILED)
    private String lineB;

    public LineTmFunc(String name, String code, String lineK1, String lineB) {
        super(name, code);
        this.lineK1 = lineK1;
        this.lineB = lineB;
    }
}
