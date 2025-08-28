package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class HeaderItem {

    @XmlFiled
    private String bitLen;
    @XmlFiled
    private String startBitLocation;
    @XmlFiled
    private String name;
    @XmlFiled
    private String role;

}
