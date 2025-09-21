package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.model.enums.XmlFiledTypeEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@XmlFiled("Satellite")
public class Satellite {

    @XmlFiled("name")
    private String name;

    @XmlFiled("name_code")
    private String nameCode;

    @XmlFiled(value = "code")
    private String code;

    @XmlFiled(value = "Revision", type = XmlFiledTypeEnum.FILED)
    private Revision revision;

    @XmlFiled(value = "TmFrames", type = XmlFiledTypeEnum.FILED)
    private TmFrames tmFrames;

    @XmlFiled(value = "FrameZones", type = XmlFiledTypeEnum.FILED)
    private FrameZones frameZones;

    @XmlFiled(value = "Operators", type = XmlFiledTypeEnum.FILED)
    private List<Operator> operators;

    @XmlFiled(value = "TmPktHeader", type = XmlFiledTypeEnum.FILED)
    private List<HeaderItem> tmPktHeader = new ArrayList<>();

    @XmlFiled(value = "SubSystems", type = XmlFiledTypeEnum.FILED)
    private List<SubSystem> subSystems;

    public Satellite(String name, String nameCode, String code, Revision revision, List<Operator> operators) {
        this.name = name;
        this.nameCode = nameCode;
        this.code = code;
        this.revision = revision;
        this.operators = operators;
    }
}
