package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@XmlFiled("TmFunc")
public class TmFunc {

    @XmlFiled
    protected String name;

    @XmlFiled
    protected String code;

    public TmFunc(String name) {
        this.name = name;
    }

    public TmFunc(String name, String code) {
        this.name = name;
        this.code = code;
    }
}
