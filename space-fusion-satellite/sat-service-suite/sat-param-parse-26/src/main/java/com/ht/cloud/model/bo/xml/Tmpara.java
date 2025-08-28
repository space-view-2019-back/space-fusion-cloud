package com.ht.cloud.model.bo.xml;


import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.constant.GlobalConstant26;
import com.ht.cloud.model.enums.XmlFiledTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class Tmpara {

    @XmlFiled(value = "Code", type = XmlFiledTypeEnum.FILED)
    private String code;

    @XmlFiled(value = "Name", type = XmlFiledTypeEnum.FILED)
    private String name;

    @XmlFiled(value = "Direction", type = XmlFiledTypeEnum.FILED)
    private String direction = GlobalConstant26.BIT_SORT_LTOH;

    @XmlFiled(value = "Condition", type = XmlFiledTypeEnum.FILED)
    private String condition;

//    @XmlFiled(onlyShowNodes=true,type = XmlFiledTypeEnum.FILED)
//    private List<InputType> inputTypeList = new ArrayList<>();

    @XmlFiled(value = "InputType", type = XmlFiledTypeEnum.FILED)
    private InputType inputType;

    @XmlFiled(value = "Calibration", type = XmlFiledTypeEnum.FILED)
    private String calibration;

    @XmlFiled(value = "OutputType", type = XmlFiledTypeEnum.FILED)
    private String outputType;

    @XmlFiled(value = "TmFuncSpecial", type = XmlFiledTypeEnum.FILED)
    private String tmFuncSpecial;

    @XmlFiled(onlyShowNodes = true, type = XmlFiledTypeEnum.EMPTY)
    private List<TmFunc> tmFuncList = new ArrayList<>();


//    @XmlFiled(type = XmlFiledTypeEnum.FILED)
//    private TmFunc tmFunc;

    @XmlFiled(value = "Unit", type = XmlFiledTypeEnum.FILED)
    private String unit;

    @XmlFiled(value = "Display", type = XmlFiledTypeEnum.FILED)
    private String display;

    @XmlFiled(value = "PhysicsDetail", type = XmlFiledTypeEnum.FILED)
    private List<PhysicsDetailList> physicsDetail = new ArrayList<>();

    @XmlFiled(value = "Pos", type = XmlFiledTypeEnum.FILED)
    private List<GetData> posList = new ArrayList<>();

    @XmlFiled(value = "Range", type = XmlFiledTypeEnum.FILED)
    private String range;


    public void setTmFunc(TmFunc tmFunc) {
        tmFuncList.add(tmFunc);
    }
}
