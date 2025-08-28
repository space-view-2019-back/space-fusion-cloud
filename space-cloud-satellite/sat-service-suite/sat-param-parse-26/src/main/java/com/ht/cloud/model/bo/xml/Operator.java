package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@XmlFiled("Operator")
public class Operator {

    @XmlFiled
    private String name;

    @XmlFiled
    private String desc;

}
