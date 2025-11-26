package com.ht.cloud.utils;

import com.ht.cloud.model.enums.RelationalOperatorsEnum;
import com.sf.core.utils.RegexUtil;
import org.apache.commons.lang3.StringUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * @author WangHuan
 * @date 2021年4月28日
 */
public class StringUtil extends org.apache.commons.lang3.StringUtils {

    public final static String BRACKETS_FORMAT = "(%s)";
    public final static String BRACKETS_CHANGE_FORMAT = "(%s->%s)";
    public final static String SUB_STR = "-";
    public final static String ADD_STR = "+";

    public final static String BEFORE_JUDGE = "beforeJudge";
    public final static String AFTER_JUDGE = "afterJudge";
    public final static String SEND_STATION = "sendStation";

    public static final String RULE_KEY_FMT = "%s_%s";


    /**
     * @param paraName 参数名
     * @param procDesc 处理描述
     * @param ruleDesc 规则描述
     * @return 返回  procDesc 和 ruleDesc 规则相对应的参数名描述
     * eg: parseProcDesc("B4：电机开关状态", "0-电机关|1-电机开", "(0)")
     * 返回B4：电机开关状态(电机关)
     */
    public static String parseProcDesc(String paraName, String procDesc, String ruleDesc) {
        if (isEmpty(procDesc)) {
            return paraName + ruleDesc;
        }
        // 取第一个字符串
        String checkStr = ruleDesc.substring(1, ruleDesc.length() - 1).split(",")[0];
        for (String desc : procDesc.split("\\|")) {
            String checkDesc = (checkStr + SUB_STR);
            if (desc.contains(checkDesc)) {
                return paraName + String.format(BRACKETS_FORMAT, desc.substring(checkDesc.length()));
            }
        }
        return paraName;
    }

    public static String parseProcDesc(String procDesc, String procVal) {
        if (isEmpty(procDesc) || !isInteger(procVal)) {
            return null;
        }
        for (String desc : procDesc.split("\\|")) {
            String checkDesc = (procVal.concat(SUB_STR));
            if (desc.contains(checkDesc)) {
                return desc.substring(checkDesc.length());
            }
        }
        return null;
    }

    private static boolean isInteger(String str) {
        try {
            Integer.valueOf(str);
            return true;
        } catch (Exception e) {
        }
        return false;
    }

    public static void main(String[] args) {
        Map<String, String> strMap = new HashMap<>();
        strMap.put("1401212322667560960", "0001");
        strMap.put("1401212387276619776", "0002");

        Map<String, String> valMap = new HashMap<>();
        valMap.put("1", "OK");
        String str = "1401212322667560960 == 1 || ((1401212387276619776 == 1.023))";
        StringBuffer calcDesc = new StringBuffer();
        String[] paramIdArr = RegexUtil.getNumAndLetter(str);
        // 表达式ID及运算符替换
        for (int parIndex = 0; parIndex < paramIdArr.length; parIndex++) {
            String parId = paramIdArr[parIndex];
            // 双数为ID
            if (parIndex % 2 == 0) {
                int idIndex = str.indexOf(parId) + parId.length();
                String apendIdStr = str.substring(0, idIndex), parVal = paramIdArr[parIndex + 1];
                ;
                calcDesc.append(apendIdStr.replaceFirst(parId, strMap.get(parId)));
                str = str.substring(idIndex);
                int valIndex = str.indexOf(parVal) + parVal.length();
                // == 1
                String apendValStr = str.substring(0, valIndex);
                apendValStr = getExpressionDesc(apendValStr);
                String valStr = apendValStr.substring(apendValStr.indexOf(parVal));
                String valDesc = parseProcDesc("0-电机关|1-电机开", valStr);
                if (null != valDesc) {
                    calcDesc.append(apendValStr.replaceFirst(valStr, valDesc));
                } else {
                    calcDesc.append(apendValStr);
                }
                str = str.substring(valIndex);
            }
        }

        if (StringUtils.isNotEmpty(str)) {
            calcDesc.append(str);
        }
        System.out.println(calcDesc);
//        System.out.println(parseProcDesc("0-电机关|1-电机开", "0"));
    }


    public static String getExpressionDesc(String expression) {
        String[] exps = expression.split(StringUtils.SPACE);
        for (String exp : exps) {
            if (isEmpty(exp)) {
                continue;
            }
            RelationalOperatorsEnum operEnum = RelationalOperatorsEnum.getEnum(exp.trim());
            if (null != operEnum) {
                return expression.replaceAll(operEnum.getReplaceExp(), operEnum.getDesc());
            }
        }
        return expression;
    }

}
