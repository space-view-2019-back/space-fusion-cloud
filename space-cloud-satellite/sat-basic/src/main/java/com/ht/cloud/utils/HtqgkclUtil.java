package com.ht.cloud.utils;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.XmlUtil;
import com.ht.cloud.model.entity.BHtqgkclParam;
import com.sf.core.utils.StrUtil;
import lombok.Data;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class HtqgkclUtil {

    public static List<BHtqgkclParam> parseXml(File xmlFile) {
        Document doc = XmlUtil.readXML(xmlFile);
        Element root = doc.getDocumentElement();
        List<Element> paramElements = XmlUtil.getElements(root, "Param");
        List<BHtqgkclParam> paramList = new ArrayList<>();
        for (Element paramElement : paramElements) {
            BHtqgkclParam param = new BHtqgkclParam();
            param.setSourceFile(xmlFile.getName());
            param.setQc(Integer.parseInt(XmlUtil.elementText(paramElement, "QC")));
            param.setRq(XmlUtil.elementText(paramElement, "RQ"));
            param.setSj(XmlUtil.elementText(paramElement, "SJ"));
            param.setT(new BigDecimal(XmlUtil.elementText(paramElement, "T")));
            param.setV(new BigDecimal(XmlUtil.elementText(paramElement, "V")));
            param.setRh(new BigDecimal(XmlUtil.elementText(paramElement, "RH")));
            param.setAxis(new BigDecimal(XmlUtil.elementText(paramElement, "Axis")));
            param.setEccentricity(new BigDecimal(XmlUtil.elementText(paramElement, "Eccentricity")));
            param.setInclination(new BigDecimal(XmlUtil.elementText(paramElement, "Inclination")));
            param.setRaan(new BigDecimal(XmlUtil.elementText(paramElement, "RAAN")));
            param.setArgOfPer(new BigDecimal(XmlUtil.elementText(paramElement, "ArgOfPer")));
            param.setMeanAn(new BigDecimal(XmlUtil.elementText(paramElement, "MeanAn")));
            param.setDataTime(LocalDateTimeUtil.parse(param.getRq() + StrUtil.SPACE + param.getSj(), DatePattern.NORM_DATETIME_MS_PATTERN));
            param.setCreateTime(LocalDateTime.now());
            paramList.add(param);
        }
        return paramList;
    }


    public static void main(String[] args) {
        File xmlFile = new File("C:\\Users\\wh\\Downloads\\02_55137_OP_HTQGKCL_B20240619_103106_0001.xml");
        System.out.println(parseXml(xmlFile));
    }

}
