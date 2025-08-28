package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.model.enums.XmlFiledTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@XmlFiled("TmPkt")
public class TmPkt {

    @XmlFiled
    private String name;

    @XmlFiled
    private String dateTime;

    @XmlFiled(value = "应用过程标识符", append = "0x", type = XmlFiledTypeEnum.FILED)
    private String pkgMark;

    @XmlFiled(value = "包长", type = XmlFiledTypeEnum.FILED)
    private Integer pkgLength;

    @XmlFiled(value = "Condition", type = XmlFiledTypeEnum.FILED)
    private String condition;

    @XmlFiled(value = "TmParas", type = XmlFiledTypeEnum.FILED)
    private List<Tmpara> tmParas = new ArrayList<>();
}
