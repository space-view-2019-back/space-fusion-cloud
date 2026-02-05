package com.ht.cloud.utils;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.dingtalk.api.DefaultDingTalkClient;
import com.dingtalk.api.request.OapiRobotSendRequest;
import com.dingtalk.api.response.OapiRobotSendResponse;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.ht.cloud.model.entity.SDingTalkLog;
import com.ht.cloud.model.vo.ding.DingBootVo;
import com.sf.core.utils.Base64Util;
import com.sf.core.utils.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * @program: SatManager
 * @description:机器人工具类 每个机器人每分钟最多发送20条 , 限制6 个机器人/群
 * @author: JiachengLai
 * @create: 2020-02-18
 **/

@Slf4j
@Component
public class RobotHelperUtil {
    /**
     * 消息类型
     */
    private static final String MSG_TYPE_MARKDOWN = "markdown";

    /**
     * 生成钉钉消息内容
     *
     */
    public static String getDingMsg(DingTalkMessage msg) {
        StringBuilder markdownText = new StringBuilder();
        /* 添加提示消息 */
        if (msg.getAddTitleAndTime()) {
            markdownText = new StringBuilder(RobotHelperUtil.addTitleAndTime(msg.getTitle(), markdownText.toString()));
        }
        markdownText.append(msg.getContent());
        if (!CollectionUtils.isEmpty(msg.getMobileList())) {
            // 发送消息并@ 以下手机号联系人
            OapiRobotSendRequest.At at = new OapiRobotSendRequest.At();
            at.setAtMobiles(msg.getMobileList());
            markdownText.append("\n\n");
            for (String mobile : msg.getMobileList()) {
                markdownText.append("@").append(mobile);
            }
        }
        return markdownText.toString();
    }


    /**
     * 调用钉钉SDK发送钉钉消息
     *
     * @param msg   消息对象
     * @param robot 机器人对象
     * @return 成功 true | 失败false
     */
    public static boolean sendMessageByMarkdown(DingTalkMessage msg, DingBootVo robot) {
        DefaultDingTalkClient client = getInstanceSignUrl(robot.getWebhook(), robot.getSignKey());
        OapiRobotSendRequest request = new OapiRobotSendRequest();
        if (!CollectionUtils.isEmpty(msg.getMobileList())) {
            // 发送消息并@ 以下手机号联系人
            OapiRobotSendRequest.At at = new OapiRobotSendRequest.At();
            at.setAtMobiles(msg.getMobileList());
            request.setAt(at);
        }
        OapiRobotSendRequest.Markdown markdown = new OapiRobotSendRequest.Markdown();
        markdown.setTitle(msg.getTitle());
        markdown.setText(getDingMsg(msg));
        request.setMsgtype(RobotHelperUtil.MSG_TYPE_MARKDOWN);
        request.setMarkdown(markdown);
        OapiRobotSendResponse response = new OapiRobotSendResponse();
        try {
            response = client.execute(request);
        } catch (Exception e) {
            log.error("发送Markdown消息失败，" + e);
        }
        /* 记录钉钉消息 */
        boolean isSendSuccess = (null != response && response.isSuccess());
        ServiceUtil.instance.getDingTalkLogService()
                .lambdaUpdate().eq(SDingTalkLog::getId,msg.getMessageId())
                .set(SDingTalkLog::getRobotId,robot.getId())
                .set(SDingTalkLog::getIsSendSuccess,isSendSuccess).update();
        ServiceUtil.instance.getRedisService().hDel(SatRedisGlobalConstant.HASH_SMC_INFORMATION_DING_MSG_LOCK,msg.getMessageId().toString());
        return isSendSuccess;
    }

    /**
     * 调用钉钉SDK发送钉钉消息
     *
     * @param robot 机器人对象
     * @return 成功 true | 失败false
     */
    public static boolean test(BDingTalkRobot robot) {
        DefaultDingTalkClient client = getInstanceSignUrl(robot.getWebhook(), robot.getSignKey());
        OapiRobotSendRequest request = new OapiRobotSendRequest();
        OapiRobotSendRequest.Markdown markdown = new OapiRobotSendRequest.Markdown();
        markdown.setTitle(LocalDateTimeUtil.formatNormal(LocalDateTimeUtil.now()));
        markdown.setText("这是一条测试消息");
        request.setMsgtype(RobotHelperUtil.MSG_TYPE_MARKDOWN);
        request.setMarkdown(markdown);
        OapiRobotSendResponse response = new OapiRobotSendResponse();
        try {
            response = client.execute(request);
        } catch (Exception e) {
            log.error("发送Markdown消息失败，" + e);
            return false;
        }
        /* 记录钉钉消息 */
        return (null != response && response.isSuccess());
    }

    /**
     * 在标题后拼接当前时间
     *
     * @param title        标题
     * @param markdownText 消息文本
     * @return 拼接之后的字符串
     */
    private static String addTitleAndTime(String title, String markdownText) {
        markdownText = MarkdownUtil.generateBoldContent(title) + "\n\n"
                + MarkdownUtil.generateBoldContent(DateUtil.formatByDefault(new Date())) + "\n\n" + markdownText;
        return markdownText;
    }

    /**
     * 根据机器人对象对象生成DefaultDingTalkClient自签实例
     *
     * @return DefaultDingTalkClient自签实例
     */
    public static DefaultDingTalkClient getInstanceSignUrl(String webhook, String signKey) {
        StringBuffer urlBuffer = new StringBuffer(webhook);
        // 获取时间戳
        Long timestamp = System.currentTimeMillis();
        // 把时间戳和密钥拼接成字符串，中间加入一个换行符
        String stringToSign = timestamp + "\n" + signKey;
        try {
            // 声明一个Mac对象，用来操作字符串
            Mac mac = Mac.getInstance("HmacSHA256");
            // 初始化Mac对象，设置Mac对象操作的字符串是UTF-8类型，加密方式是SHA256
            mac.init(new SecretKeySpec(signKey.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            // 把字符串转化成字节形式
            byte[] signData = mac.doFinal(stringToSign.getBytes(StandardCharsets.UTF_8));
            // 把上面的字符串进行Base64加密后再进行URL编码
            String sign = URLEncoder.encode(Base64Util.encodeToString(signData, false), "UTF-8");
            urlBuffer.append("&timestamp=").append(timestamp).append("&sign=").append(sign);
            return new DefaultDingTalkClient(urlBuffer.toString());
        } catch (Exception e) {
            log.error("钉钉机器人自签出错...Please check it");
        }
        return new DefaultDingTalkClient(urlBuffer.toString());
    }
}
