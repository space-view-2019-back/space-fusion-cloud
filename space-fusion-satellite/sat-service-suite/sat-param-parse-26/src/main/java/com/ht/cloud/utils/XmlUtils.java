package com.ht.cloud.utils;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.annotation.XmlFiled;
import com.ht.cloud.model.bo.xml.*;
import org.dom4j.Document;
import org.dom4j.DocumentHelper;
import org.dom4j.Element;
import org.dom4j.io.OutputFormat;
import org.dom4j.io.XMLWriter;

import java.io.FileWriter;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class XmlUtils {

    private static String PKG_26 = "com.ht.cloud";

    /**
     * @param document
     * @param data
     * @return
     * @throws Exception
     */
    private static void setElement(Document document, Object data) throws Exception {
        String elmName = getFiledName(data);
        Element rootElement = document.addElement(elmName);
        setElement(rootElement, data, elmName, true);
    }


    private static Element setElement(Element element, Object data, boolean setAttr) throws Exception {
        String elmName = getFiledName(data);
        return setElement(element, data, elmName, setAttr);
    }

    private static Element setElement(Element element, Object data, String elmName, boolean setAttr) throws Exception {
        // 属性名称为空，直接拿实体类里面的的属性
        Element addElement = element.addElement(elmName);
        if (setAttr) {
            setAttributeOrValue(addElement, data, data.getClass());
        }
        return addElement;
    }

    private static String getFiledName(Object data) {
        Class<?> cls = data.getClass();
        XmlFiled elm = cls.getAnnotation(XmlFiled.class);
        String elmName = cls.getSimpleName();
        if (ObjectUtil.isNotNull(elm) && StrUtil.isNotEmpty(elm.value())) {
            elmName = elm.value();
        }
        return elmName;
    }


    private static void setAttributeOrValue(Element metadata, Object data, Class<?> cls) throws Exception {
        List<Field> fieldList = Arrays.stream(cls.getDeclaredFields()).collect(Collectors.toList());
        if (ObjectUtil.isNotNull(cls.getSuperclass())) {
            fieldList.addAll(Arrays.stream(cls.getSuperclass().getDeclaredFields()).collect(Collectors.toList()));
        }
        for (Field field : fieldList) {
            field.setAccessible(true);
            /* 判斷子類是否需要递归显示 */
            Object filedObj = field.get(data);
            XmlFiled xmlFiled = field.getAnnotation(XmlFiled.class);
            String filedName = field.getName();
            if (ObjectUtil.isNotNull(xmlFiled)) {
                if (StrUtil.isNotEmpty(xmlFiled.value())) {
                    filedName = xmlFiled.value();
                }
            } else {
               throw new InvalidParamException(cls.getName() + " @@@ " + filedName + "必须配置 XmlFiled");
            }
            if (ObjectUtil.isNull(filedObj)) {
                setAttributeOrValue(xmlFiled, metadata, filedName, StrUtil.EMPTY);
            } else {
                if (filedObj.getClass().getName().contains(PKG_26)) {
                    setElement(metadata, filedObj, filedName, true);
                } else if (filedObj instanceof List) {
                    Element appendElm = metadata;
                    List objList = (List) filedObj;
                    if (!xmlFiled.onlyShowNodes()) {
                        appendElm = setElement(metadata, objList, filedName, false);
                    }
                    for (int index = 0; index < objList.size(); index++) {
                        Object idxObj = objList.get(index);
                        Element subElm = setElement(appendElm, idxObj, false);
                        setAttributeOrValue(subElm, idxObj, idxObj.getClass());
                    }
                } else {
                    // 基础设置类型
                    String elmValue = xmlFiled.append() + filedObj;
                    setAttributeOrValue(xmlFiled, metadata, filedName, elmValue);
                }
            }
        }
    }

    private static void setAttributeOrValue(XmlFiled xmlFiled, Element metadata, String filedName, String elmValue) {
        switch (xmlFiled.type()) {
            case ATTRIBUTE:
                if (StrUtil.isNotEmpty(elmValue)) {
                    metadata.addAttribute(filedName, elmValue);
                }
                break;
            case FILED:
                Element addElm = metadata.addElement(filedName);
                addElm.setText(elmValue);
                break;
            case ONLY_VALUE:
                metadata.setText(elmValue);
            default:
                break;
        }
    }

    public static void transformXml(Satellite satellite, String xmlPath) throws Exception {
        String tempPath = xmlPath + satellite.getName() + "_temp.xml", finishPath = xmlPath + satellite.getName() + ".xml";
        // 创建输出格式化器
        OutputFormat format = OutputFormat.createPrettyPrint();
        format.setEncoding("UTF-8");
        // 创建Document对象
        Document document = DocumentHelper.createDocument();
        setElement(document, satellite);
        // 创建XML写入器
        XMLWriter writer = new XMLWriter(new FileWriter(tempPath), format);
        // 写出XML文档
        writer.write(document);
        writer.close();
        List<String> xmlDataList = FileUtil.readLines(tempPath, "UTF-8");
        xmlDataList.remove(xmlDataList.size() - 1);
        xmlDataList.remove(xmlDataList.size() - 1);
        xmlDataList.remove(1);
        xmlDataList.remove(1);
        xmlDataList.addAll(Arrays.stream(APPEND_XML_CONTENT.split("@@")).collect(Collectors.toList()));
        FileUtil.writeLines(xmlDataList, finishPath, "UTF-8");
        FileUtil.del(tempPath);
    }

    static String APPEND_XML_CONTENT = "<TmFuncs>@@" +
            "<TmFunc name=\"无符号整型数据的直读处理\" code=\"Func0001\" detaildesc=\"针对无符号整型数据的直读处理\" returnType=\"无符号整型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"补码整型数据的直读处理\" code=\"Func0002\" detaildesc=\"针对补码整型数据的直读处理\" returnType=\"补码整型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"单精度浮点型数据的直读处理\" code=\"Func0003\" detaildesc=\"针对单精度浮点型数据的直读处理\" returnType=\"单精度浮点型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"双精度浮点型数据的直读处理\" code=\"Func0004\" detaildesc=\"针对双精度浮点型数据的直读处理\" returnType=\"双精度浮点型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"加法处理\" code=\"Func0005\" detaildesc=\"加法处理，输出双精度浮点数\" returnType=\"双精度浮点型\" localcode=\"add\">@@" +
            "            <InputModulu name=\"加数数组\" type=\"双精度浮点型数组\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"减法处理\" code=\"Func0006\" detaildesc=\"减法处理，输出双精度浮点数\" returnType=\"双精度浮点型\" localcode=\"sub\">@@" +
            "            <InputModulu name=\"减数数组\" type=\"双精度浮点型数组\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"乘法处理\" code=\"Func0007\" detaildesc=\"乘法处理，输出双精度浮点数\" returnType=\"双精度浮点型\" localcode=\"mul\">@@" +
            "            <InputModulu name=\"乘数数组\" type=\"双精度浮点型数组\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"除法处理\" code=\"Func0008\" detaildesc=\"除法处理，输出双精度浮点数\" returnType=\"双精度浮点型\" localcode=\"div\">@@" +
            "            <InputModulu name=\"除数数组\" type=\"双精度浮点型数组\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"取余处理\" code=\"Func0009\" detaildesc=\"取余处理，输出补码整型数\" returnType=\"补码整型\" localcode=\"mod\">@@" +
            "            <InputModulu name=\"除数数组\" type=\"补码整型\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"遥测线性处理公式\" code=\"Func0010\" detaildesc=\"针对遥测进行线性处理，为y=k1*k*x+b\" returnType=\"双精度浮点型\" localcode=\"lineAB\">@@" +
            "            <InputModulu name=\"比例系数k1\" type=\"双精度浮点型\" />@@" +
            "            <InputModulu name=\"偏移量b\" type=\"双精度浮点型\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"分段线性处理\" code=\"Func0011\" detaildesc=\"本公式用于进行分段线性处理，输入系数为源码分段数组[V1 V2 V3...Vn]、比例系数数组[k0 k1 k2 k3..kn]和偏移量数组[b0 b1 b2 b3..bn]\" returnType=\"双精度浮点型\" localcode=\"QS0301F0011\">@@" +
            "            <InputModulu name=\"分段数组V\" type=\"双精度浮点型数组\" />@@" +
            "            <InputModulu name=\"拟合系数数组k1\" type=\"双精度浮点型数组\" />@@" +
            "            <InputModulu name=\"拟合系数数组b\" type=\"双精度浮点型数组\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"分段线性插值\" code=\"Func0012\" detaildesc=\"本公式用于进行分段线性插值，输入系数为参数值数组[V1 V2 V3..Vn]，双精度浮点型数组；工程值数组[C1 C2 C3..Cn]，双精度浮点型数组\" returnType=\"双精度浮点型\" localcode=\"lineIN\">@@" +
            "            <InputModulu name=\"参数值数组\" type=\"双精度浮点型数组\" />@@" +
            "            <InputModulu name=\"工程值数组\" type=\"双精度浮点型数组\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"遥测多项式拟合处理公式\" code=\"Func0013\" detaildesc=\"针对遥测进行多项式拟合得到遥测工程值\" returnType=\"双精度浮点型\" localcode=\"poly\">@@" +
            "            <InputModulu name=\"拟合系数数组K\" type=\"双精度浮点型数组\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"热敏电阻遥测处理第一种公式\" code=\"Func0014\" detaildesc=\"物理连接为第一种电阻下接情况的热敏电阻处理公式\" returnType=\"双精度浮点型\" localcode=\"QS0301F0014\">@@" +
            "            <InputModulu name=\"拉偏电阻R1\" type=\"双精度浮点型\" />@@" +
            "            <InputModulu name=\"上拉电源Vs\" type=\"双精度浮点型\" />@@" +
            "            <InputModulu name=\"公式系数a\" type=\"双精度浮点型\" />@@" +
            "            <InputModulu name=\"公式系数b\" type=\"双精度浮点型\" />@@" +
            "            <InputModulu name=\"公式系数c\" type=\"双精度浮点型\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"热敏电阻遥测处理第二种公式\" code=\"Func0015\" detaildesc=\"物理连接为第二种电阻上接情况的热敏电阻处理公式\" returnType=\"双精度浮点型\" localcode=\"QS0301F0015\">@@" +
            "            <InputModulu name=\"拉偏电阻R1\" type=\"双精度浮点型\" />@@" +
            "            <InputModulu name=\"上拉电源Vs\" type=\"双精度浮点型\" />@@" +
            "            <InputModulu name=\"公式系数a\" type=\"双精度浮点型\" />@@" +
            "            <InputModulu name=\"公式系数b\" type=\"双精度浮点型\" />@@" +
            "            <InputModulu name=\"公式系数c\" type=\"双精度浮点型\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"带关联的负12V电压遥测处理\" code=\"Func0016\" detaildesc=\"带关联系数的负12V遥测处理方法，需要使用正12V遥测作为输入遥测参数并使用设定的系数进行计算\" returnType=\"双精度浮点型\" localcode=\"QS0301F0016\">@@" +
            "            <InputModulu name=\"负电压比例系数k1\" type=\"双精度浮点型\" />@@" +
            "            <InputModulu name=\"负电压常值系数b\" type=\"双精度浮点型\" />@@" +
            "            <InputModulu name=\"正电压比例系数k2\" type=\"双精度浮点型\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"绝对值\" code=\"Func0019\" detaildesc=\"求绝对值后的结果，不改变遥测参数的数据类型\" returnType=\"无符号整型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"反正弦函数\" code=\"Func0020\" detaildesc=\"反正弦函数\" returnType=\"双精度浮点型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"反余弦函数\" code=\"Func0021\" detaildesc=\"反余弦函数\" returnType=\"双精度浮点型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"反正切函数\" code=\"Func0022\" detaildesc=\"反正切函数\" returnType=\"双精度浮点型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"正弦函数\" code=\"Func0023\" detaildesc=\"正弦函数\" returnType=\"双精度浮点型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"余弦函数\" code=\"Func0024\" detaildesc=\"余弦函数\" returnType=\"双精度浮点型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"正切函数\" code=\"Func0025\" detaildesc=\"正切函数\" returnType=\"双精度浮点型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"数据切割\" code=\"Func0026\" detaildesc=\"数据切割\" returnType=\"双精度浮点型\" localcode=\"\">@@" +
            "            <InputModulu name=\"配置常数\" type=\"无限制\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"分式\" code=\"Func0027\" detaildesc=\"分式\" returnType=\"双精度浮点型\" localcode=\"\">@@" +
            "            <InputModulu name=\"配置常数\" type=\"无限制\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"分式\" code=\"Func0028\" detaildesc=\"分式\" returnType=\"双精度浮点型\" localcode=\"\">@@" +
            "            <InputModulu name=\"输出0的分支线性计算\" type=\"输出0的分支线性计算\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"自然对数\" code=\"Func0029\" detaildesc=\"自然对数\" returnType=\"双精度浮点型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"任意数为底的对数\" code=\"Func0030\" detaildesc=\"任意数为底的对数\" returnType=\"双精度浮点型\" localcode=\"\">@@" +
            "            <InputModulu name=\"配置常数\" type=\"无限制\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"求余数\" code=\"Func0031\" detaildesc=\"求余数\" returnType=\"双精度浮点型\" localcode=\"\">@@" +
            "            <InputModulu name=\"配置常数\" type=\"双精度浮点型\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"指数函数\" code=\"Func0032\" detaildesc=\"指数函数\" returnType=\"双精度浮点型\" localcode=\"\">@@" +
            "            <InputModulu name=\"配置常数\" type=\"无限制\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"取位连乘法\" code=\"Func0034\" detaildesc=\"取位连乘法\" returnType=\"双精度浮点型\" localcode=\"smul\">@@" +
            "            <InputModulu name=\"取位相乘数组1\" type=\"双精度浮点型数组\" />@@" +
            "            <InputModulu name=\"取位相乘数组2\" type=\"双精度浮点型数组\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"开平方根数\" code=\"Func0035\" detaildesc=\"开平方根数\" returnType=\"双精度浮点型\" localcode=\"\" />@@" +
            "        <TmFunc name=\"温度计算公式t2\" code=\"Func0037\" detaildesc=\"温度计算公式t2\" returnType=\"双精度浮点型\" localcode=\"\">@@" +
            "            <InputModulu name=\"计算系数\" type=\"双精度浮点型数组\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"温度计算公式t3\" code=\"Func0038\" detaildesc=\"温度计算公式t3\" returnType=\"双精度浮点型\" localcode=\"\">@@" +
            "            <InputModulu name=\"计算系数\" type=\"双精度浮点型数组\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"expr表达式\" code=\"FuncExpr\" detaildesc=\"expr表达式\" returnType=\"双精度浮点型\" localcode=\"expr\">@@" +
            "            <InputTmPara name=\"Expression\" type=\"字符串\" />@@" +
            "        </TmFunc>@@" +
            "        <TmFunc name=\"ifelse表达式\" code=\"FuncIfelse\" detaildesc=\"根据给定的表达式进行计算\" returnType=\"双精度浮点型\" localcode=\"ifelse\">@@" +
            "            <InputTmPara name=\"Case\" />@@" +
            "            <InputTmPara name=\"Expression\" />@@" +
            "            <InputTmPara name=\"Default\" optional=\"true\" />@@" +
            "        </TmFunc>@@" +
            "    </TmFuncs>@@" +
            "    <InputTypes>@@" +
            "        <InputType name=\"无符号整数\" code=\"format01\" detaildesc=\"将输入的无符号整数数原码转换成系统的无符号整数\" returnType=\"无符号整数\" localcode=\"toui\" />@@" +
            "        <InputType name=\"补码整数\" code=\"format02\" detaildesc=\"将输入的非规整的补码数原码转换成系统的规整补码数\" returnType=\"补码整数\" localcode=\"cvtintn\">@@" +
            "            <Item name=\"Signbit\" type=\"无符号整数\" />@@" +
            "        </InputType>@@" +
            "        <InputType name=\"单精度浮点数\" code=\"format03\" detaildesc=\"将输入的单精度浮点数原码转换成系统的单精度浮点数\" returnType=\"单精度浮点数\" localcode=\"f32\" />@@" +
            "        <InputType name=\"双精度浮点数\" code=\"format04\" detaildesc=\"将输入的双精度浮点数原码转换成系统的双精度浮点数\" returnType=\"双精度浮点数\" localcode=\"f64\" />@@" +
            "    </InputTypes>@@" +
            "    <Calibrations>@@" +
            "        <Calibration name=\"0.02V校准\" code=\"calibration01\" detaildesc=\"将输入的无符号整数数原码转换成系统的无符号整数\" returnType=\"无符号整型\" localcode=\"QS0301Mul002\" />@@" +
            "        <Calibration name=\"一般电平校准\" code=\"calibration02\" detaildesc=\"将输入的双精度浮点数原码转换成系统的双精度浮点数\" returnType=\"双精度浮点型\" localcode=\"mul\">@@" +
            "            <Item name=\"CalibrationUnit\" type=\"双精度浮点型\" />@@" +
            "        </Calibration>@@" +
            "    </Calibrations>@@" +
            "</Satellite>@@";


    public static void main(String[] args) {
        try {
            Tmpara tmpara = new Tmpara();
            tmpara.setName("ppx");
            String xmlName = tmpara.getName();
            Object xmlObj = tmpara;
            tmpara.getTmFuncList().add(new LineTmFunc("ycFunctionTypeEnum.getDesc()", "ycFunctionTypeEnum.getType26()", "String.valueOf(kbArrays[0])", "String.valueOf(kbArrays[1]))"));
            tmpara.getTmFuncList().add(new TmFunc("ycFunctionTypeEnum.getDesc()", "ycFunctionTypeEnum.getType26()"));
            tmpara.getTmFuncList().add(new CurveFitFunc("ycFunctionTypeEnum.getDesc()", "ycFunctionTypeEnum.getType26()", "String.valueOf(kbArrays[0])"));
            tmpara.getPhysicsDetail().add(new PhysicsDetailList("1"));
            tmpara.getPhysicsDetail().add(new PhysicsDetailList("2"));
            tmpara.getPhysicsDetail().add(new PhysicsDetailList("3"));
            String xmlPath = "E:\\test_data\\" + xmlName + "_tset.xml";
            Satellite satellite = new Satellite();
            satellite.setName("ppx");
            satellite.setCode("pp1x");
            satellite.setNameCode("pp1213123x");
            satellite.setRevision(new Revision("11111", "2222222222"));
            transformXml(satellite, xmlPath);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
