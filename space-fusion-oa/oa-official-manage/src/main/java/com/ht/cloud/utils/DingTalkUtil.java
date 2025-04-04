package com.ht.cloud.utils;

import cn.hutool.core.util.ObjectUtil;
import com.aliyun.dingtalkrobot_1_0.Client;
import com.aliyun.teaopenapi.models.Config;
import com.dingtalk.api.DefaultDingTalkClient;
import com.dingtalk.api.request.OapiRobotSendRequest;
import com.dingtalk.api.response.OapiRobotSendResponse;
import com.ht.cloud.model.dto.ding.DingRobotConfigDTO;
import com.ht.cloud.model.dto.ding.DingRobotMessageDTO;
import com.sf.core.utils.Base64Util;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * 发送钉钉消息工具类
 * 关联应用凭证为钉钉机器人应用
 */
@Slf4j
public class DingTalkUtil {

    /**
     * 使用 Token 初始化账号Client
     *
     * @return Client
     * @throws Exception
     */
    public static Client createClient() throws Exception {
        Config config = new Config();
        config.protocol = "https";
        config.regionId = "central";
        return new Client(config);
    }

    /**
     * 调用钉钉SDK发送钉钉消息
     * @param robot 机器人对象
     * @return 成功 true | 失败false
     */
    public static boolean createDingRobotNotify(DingRobotMessageDTO messageDTO, DingRobotConfigDTO robot) {
        DefaultDingTalkClient client = getInstanceSignUrl(robot);
        StringBuilder markdownText = new StringBuilder(generateBoldContent(messageDTO.getTitle()));
        markdownText.append(LINE_BREAK) .append(messageDTO.getContent());
        log.info("发起钉钉机器人通知：{}",messageDTO.getTitle());

        OapiRobotSendRequest request = new OapiRobotSendRequest();
        OapiRobotSendRequest.Markdown markdown = new OapiRobotSendRequest.Markdown();
        markdown.setTitle(messageDTO.getTitle());
        markdown.setText(markdownText.toString());
        request.setMsgtype(MSG_TYPE_MARKDOWN);
        request.setMarkdown(markdown);
        OapiRobotSendResponse response = new OapiRobotSendResponse();
        try {
            response = client.execute(request);
        } catch (Exception e) {
            log.error("发送Markdown消息失败，" + e);
        }
        /* 记录钉钉消息 */
        return ObjectUtil.isNotNull(response) && response.isSuccess();
    }

    /**
     * 根据机器人对象对象生成DefaultDingTalkClient自签实例
     *
     * @param robot
     * @return DefaultDingTalkClient自签实例
     */
    public static DefaultDingTalkClient getInstanceSignUrl(DingRobotConfigDTO robot) {
        StringBuffer urlBuffer = new StringBuffer(robot.getWebhook());
        // 获取时间戳
        Long timestamp = System.currentTimeMillis();
        // 把时间戳和密钥拼接成字符串，中间加入一个换行符
        String stringToSign = timestamp + "\n" + robot.getSignKey();
        try {
            // 声明一个Mac对象，用来操作字符串
            Mac mac = Mac.getInstance("HmacSHA256");
            // 初始化Mac对象，设置Mac对象操作的字符串是UTF-8类型，加密方式是SHA256
            mac.init(new SecretKeySpec(robot.getSignKey().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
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

    public static String generateBoldContent(String content) {
        return "**" + content + "**";
    }

    public static final String LINE_BREAK = "\n\n";

    /**
     * 消息类型
     */
    private static final String MSG_TYPE_MARKDOWN = "markdown";

}
