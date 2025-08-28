package com.ht.cloud.utils.quartz;

import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.quartz.CronExpression;
import org.quartz.TriggerUtils;
import org.quartz.impl.triggers.CronTriggerImpl;

import java.text.ParseException;
import java.util.Date;
import java.util.List;

/**
 * @program: SatManager
 * @description:
 * @author: JiachengLai
 * @create: 2020-01-16
 **/

@Slf4j
public class QuartzUtils {
    /**
     * 校验定时任务格式
     */
    public static boolean isValidExpressionStr(String expressionStr) {
        if (StrUtil.isBlank(expressionStr)) {
            return false;
        }
        return CronExpression.isValidExpression(expressionStr);
    }

    /**
     * 校验表达式是否能触发(相对于当前时间)
     */
    public static boolean isCanDoExpression(String expressionStr) {
        // 先判断表达式格式是否正确
        if (!isValidExpressionStr(expressionStr)) {
            return false;
        }
        CronTriggerImpl triggerImpl = new CronTriggerImpl();
        try {
            triggerImpl.setCronExpression(expressionStr);
        } catch (ParseException e) {
            log.error("msg", e);
        }
        Date date = triggerImpl.computeFirstFireTime(null);
        return date != null && date.after(new Date());
    }

    /**
     * 获取一段时间内可以运行日期
     */
    public static List<Date> getCanDoBetween(String expressionStr, Date beginDate, Date endDate) throws ParseException {
        // 先判断表达式格式是否正确
        if (!isValidExpressionStr(expressionStr)) {
            return null;
        }
        if (endDate.before(beginDate)) {
            return null;
        }
        CronTriggerImpl triggerImpl = new CronTriggerImpl();
        triggerImpl.setCronExpression(expressionStr);
        return TriggerUtils.computeFireTimesBetween(triggerImpl, null, beginDate, endDate);

    }
}
