package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.model.enums.XmlFiledTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Revision {

    @XmlFiled(value = "Version", type = XmlFiledTypeEnum.FILED)
    private String version;

    @XmlFiled(value = "Date", type = XmlFiledTypeEnum.FILED)
    private String date;

}
