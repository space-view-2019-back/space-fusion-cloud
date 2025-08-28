package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.model.enums.XmlFiledTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class GetData {

    @XmlFiled(value = "GetData", type = XmlFiledTypeEnum.ONLY_VALUE)
    private String value;

}
