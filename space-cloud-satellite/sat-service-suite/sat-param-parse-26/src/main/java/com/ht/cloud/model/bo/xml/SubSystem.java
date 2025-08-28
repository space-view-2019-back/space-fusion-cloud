package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.model.enums.XmlFiledTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@XmlFiled("SubSystem")
public class SubSystem {

    @XmlFiled
    private String name;

    @XmlFiled(value = "TmPkts", type = XmlFiledTypeEnum.FILED)
    private List<TmPkt> tmPkts = new ArrayList<>();

}
