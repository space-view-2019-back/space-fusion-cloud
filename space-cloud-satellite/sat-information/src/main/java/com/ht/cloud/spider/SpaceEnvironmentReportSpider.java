package com.ht.cloud.spider;

import cn.hutool.http.HttpUtil;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.entity.BDingTalkRobot;
import com.ht.cloud.utils.MarkdownUtil;
import lombok.extern.slf4j.Slf4j;

import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2023-10-12
 **/
@Slf4j
public class SpaceEnvironmentReportSpider {
    /**
     * 文章Map
     */
    private static Map<String, String> reportMap = new LinkedHashMap<>();

    static {
        try {
            reportMap = crawler();
            // reportMap.remove(reportMap.keySet().toArray()[0]); // 模拟数据更新
        } catch (Exception e) {
            log.error("爬取空间环境周报异常！");
            e.printStackTrace();
        }
    }

    public static void checkUpdate() {
        try {
            Map<String, String> newContentMap = crawler();
            String newReportTitle = newContentMap.keySet().stream().findFirst().get();
            if (reportMap.containsKey(newReportTitle)) {
                // do nothing
                log.info("未发现新发布的空间环境周报！最近文章:{}", newReportTitle);
                return;
            }
            /* 发现新文章，更新缓存并进行钉钉提醒 */
            // 钉钉提醒
            String newReportLink = newContentMap.get(newReportTitle);
            notifyByDingTalk(newReportTitle, newReportLink);
            // 更新缓存
            reportMap = newContentMap;
        } catch (SocketTimeoutException e) {
            // Do nothing when a timeout event occurs
        } catch (Exception e) {
            e.printStackTrace();
            warningByDingTalk();
        }
        System.out.println();
    }

    public static void warningByDingTalk() {
        // 研发运维“运维研发沟通群“钉钉群webhook & signKey
        String webhook = "https://oapi.dingtalk.com/robot/send?access_token=51acf58f61664bd76bf24fb6a9caf342acd100229a91f93ed51ebaf9770826aa",
                signKey = "SEC1bc0199802576d377e24d769a2b46e547cd4a13701e399c5f3e9d0cd83435ae9";
        DingTalkMessage msg = new DingTalkMessage();
        msg.setTitle("空间环境周报爬虫异常");
        msg.setContent("空间环境周报爬虫异常！！！！");

        List<String> mobileList = new ArrayList<>();
        msg.setMobileList(mobileList);
        BDingTalkRobot robot = new BDingTalkRobot();
        robot.setWebhook(webhook);
        robot.setSignKey(signKey);
        // RobotHelperUtil.sendMessageByMarkdown(msg, robot);
    }

    public static void notifyByDingTalk(String title, String link) {
        // 轨控组“空间环境周报“钉钉群webhook & signKey
        String webhook = "https://oapi.dingtalk.com/robot/send?access_token=2df7e522c61f139aff22ed8c02599e2b646390b7cdca15d9952ef9d75f5de837",
                signKey = "SECfa45d6bad915bfd8faecc52e33e6bcde1bff9ce039cd83cc42cb7f7d9045ab1a";
        DingTalkMessage msg = new DingTalkMessage();
        msg.setTitle("发现新发布空间环境周报");
        msg.setContent("链接：" + MarkdownUtil.generateLink(title, link));

        List<String> mobileList = new ArrayList<>();
        msg.setMobileList(mobileList);
        BDingTalkRobot robot = new BDingTalkRobot();
        robot.setWebhook(webhook);
        robot.setSignKey(signKey);
        // RobotHelperUtil.sendMessageByMarkdown(msg, robot);
    }

    public static Map<String, String> crawler() throws Exception {
        String retJson = HttpUtil.get("https://mp.weixin.qq.com/mp/appmsgalbum?action=getalbum&__biz=MzA4MTQwMTUxOA==&album_id=3269008556352290821&count=100&begin_msgid=2650113065&begin_itemidx=1&uin=&key=&pass_ticket=&wxtoken=&devicetype=&clientversion=&__biz=MzA4MTQwMTUxOA%3D%3D&appmsg_token=&x5=0&f=json");
        JSONArray articleListJson = JSONObject.parseObject(retJson).getJSONObject("getalbum_resp").getJSONArray("article_list");
        Map<String, String> reportMap = new LinkedHashMap<>();
        JSONObject articleJson = articleListJson.getJSONObject(articleListJson.size() - 1);
        String title = articleJson.getString("title");
        String link = articleJson.getString("url");
        reportMap.put(title, link);
        return reportMap;
    }

    public static void main(String[] args) throws Exception {
        log.info("crawler {} ", crawler());
    }
}
