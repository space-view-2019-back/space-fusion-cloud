package com.ht.cloud.controller;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.Method;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * 宜搭（Yida）表单实例 HTTP 调用工具
 * <p>
 * 通过表单实例ID（formInstId）+ 登录态 cookie 拉取表单实例的 schema 数据。
 * </p>
 */
@Slf4j
public class YidaHttpUtil {

    /**
     * 宜搭站点域名
     */
    private static final String HOST = "https://szhtdfh.aliwork.com";

    /**
     * 宜搭应用编码
     */
    private static final String APP_TYPE = "APP_W7XRLU5522DCMMYQRUHV";

    /**
     * 表单ID
     */
    private static final String FORM_UUID = "FORM-FDA66N81GZB0I3NJ7GNDIAH24QQ52TGH3Y93LR1";

    /**
     * 请求体占位（宜搭该接口为 POST，body 传空 JSON 对象即可）
     */
    private static final String EMPTY_BODY = "{}";

    /**
     * 连接超时/读取超时（毫秒）
     */
    private static final int TIMEOUT = 30000;

    /**
     * 查询表单实例 schema
     *
     * @param formInstId 表单实例ID，如 FINST-URA66BA1G0GD3MMW63PHOBC89DCV30THATELLVOC
     * @param cookie     宜搭登录态 cookie（必填）
     * @param csrfToken  页面端下发的 csrf token（与 cookie 配套，必填）
     * @return 宜搭接口返回的原始 JSON 字符串
     */
    public static String getInstanceSchema(String formInstId, String cookie, String csrfToken) {
        String url = buildInstanceSchemaUrl(formInstId, csrfToken);
        HttpResponse response = null;
        try {
            response = HttpRequest.of(url)
                    .method(Method.POST)
                    .headerMap(buildHeaders(formInstId, cookie), true)
                    .body(EMPTY_BODY, CONTENT_TYPE_JSON)
                    .setConnectionTimeout(TIMEOUT)
                    .setReadTimeout(TIMEOUT)
                    .charset(StandardCharsets.UTF_8)
                    .execute();
            if (!response.isOk()) {
                log.error("调用宜搭查询表单实例schema失败，formInstId={}, httpStatus={}", formInstId, response.getStatus());
                return null;
            }
            String body = response.body();
            log.info("调用宜搭查询表单实例schema成功，formInstId={}, 返回长度={}", formInstId, body == null ? 0 : body.length());
            return body;
        } catch (Exception e) {
            log.error("调用宜搭查询表单实例schema异常，formInstId={}", formInstId, e);
            return null;
        } finally {
            if (response != null) {
                response.close();
            }
        }
    }

    /**
     * 查询表单实例 schema（返回 JSON 对象）
     *
     * @param formInstId 表单实例ID
     * @param cookie     宜搭登录态 cookie
     * @param csrfToken  页面端下发的 csrf token
     * @return 宜搭接口返回的 JSON 对象，解析失败时返回 null
     */
    public static JSONObject getInstanceSchemaJson(String formInstId, String cookie, String csrfToken) {
        String body = getInstanceSchema(formInstId, cookie, csrfToken);
        if (body == null) {
            return null;
        }
        try {
            return JSON.parseObject(body);
        } catch (Exception e) {
            log.error("宜搭返回结果JSON解析失败，formInstId={}", formInstId, e);
            return null;
        }
    }

    /**
     * 拼接 instanceSchema 接口地址（formInstId、csrfToken 均由入参动态替换）
     */
    private static String buildInstanceSchemaUrl(String formInstId, String csrfToken) {
        return HOST + "/alibaba/web/" + APP_TYPE + "/query/formdata/getInstanceSchema.json"
                + "?_api=nattyFetch"
                + "&_mock=false"
                + "&formUuid=" + FORM_UUID
                + "&formInstId=" + formInstId
                + "&_csrf_token=" + csrfToken
                + "&_stamp=" + System.currentTimeMillis();
    }

    /**
     * 构造请求头
     */
    private static Map<String, String> buildHeaders(String formInstId, String cookie) {
        Map<String, String> headers = new HashMap<>(8);
        headers.put("cookie", cookie);
        headers.put("referer", HOST + "/" + APP_TYPE + "/fd?formInstId=" + formInstId);
        headers.put("accept", "application/json, text/plain, */*");
        headers.put("accept-language", "zh-CN,zh;q=0.9");
        headers.put("user-agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36");
        headers.put("x-requested-with", "XMLHttpRequest");
        headers.put("origin", HOST);
        return headers;
    }

    private static final String CONTENT_TYPE_JSON = "application/json;charset=UTF-8";

    /**
     * 本地调试入口：填入 cookie 后直接运行即可验证
     */
    public static void main(String[] args) {
        String formInstId = "FINST-URA66BA1G0GD3MMW63PHOBC89DCV30THATELLVOC";
        String cookie = "cna=SxkrISeTyDACAXjlJPZzeGJq; account=oauth_k1%3AW6ZIsmRIYwH5zzxgIEVEGAST1m5Qgo1wqX59eN76zzvbHPFSuLtEjoAxTGk03seE5rb9xlLBj5JQKuCLhU6mSZxzAl2pZeDZHG%2BNNJJ1QKQ%3D; yida_user_cookie=C2C0619B2104A7D7564B558521DB73D5C56B9F1A56F077F816FF11DEE534AEF6E979B9925F745DD358AF11FCF75434655ED8670C8CE7B23934798FE3875374FDB8C9015C11B0461AB47F54120B9135056FD93561A7BE4405B245F12DAD306F2F234FF2A9AFB30CBF9D790C7AD849414183323EE66DF2DA1BBDF186FAC86A904B86300C04029076C561E3DB3B031F25FD141A8F61A4ADE7A71ABE77C92DA2A43937C1C9FA059A684AA471B52E72310927D8A3288C5022604A95E2D942E20E3FC32F4F5DE18AD21B3BE29B51777433325FD65AD5F89C9D932240F2BC9E4031F297042AB8361812B0D72AB1F0D33209E975C5425FDD09D1528E05528D6392D827ACA7AA6A3016EC509827ED8F7D2FBAF15D6949A34C25616D1E9A5281FCA9F0A9F912C7E646ABA5C23D90FC97A15A5B5723C20297C7D0488190C6934F88FF0B65C7A5691E38488C9BA3AABCB081FF75B8C7BC135FDEB5E8E3285B54CCB5F7BA19BF; login_type=514E440D8469FCA0F295D0E60E2491CD; tianshu_corp_id=ding04fe3fbe9375715235c2f4657eb6378f; tianshu_user_identity=%7B%22inIndustry%22%3Afalse%2C%22innerCorp%22%3Atrue%2C%22userIdentitySet%22%3A%5B%22CORP_INNER%22%5D%7D; corp_industry_info=%7B%22hasIndustryAddressBook%22%3Afalse%2C%22industryType%22%3A%22INDUSTRY_DINTALK_GOV%22%7D; tianshu_corp_user=ding04fe3fbe9375715235c2f4657eb6378f_012366631420944375; tianshu_csrf_token=58c05662-f94a-4129-8c9c-00ab2b2f9171; c_csrf=58c05662-f94a-4129-8c9c-00ab2b2f9171; xlly_s=1; tfstk=gtTZq_9_QV3wu8HkaQbqUycoF6_OSZk7IE6fiIAc1OXGCoNViLpWhim9hqyDKI_1mAQ6up8XmtHTWPVCAeKzjljcm6BpRePO6iCT9k6HFE92MfCcnKvVhhiIPCdOkZD7u4gW69wSpiLNo-OhWsgWn7woPCdTt5ymNH0S0bPHOsXDnGX3-_BhitXMnwAhi94GiPf0KX5AKZfgoPfn-_5zj14MnBcFM9XcoZvc-X5AKtbcobjpndUFLG0uWRUomJ5ObTAGLzRp81jUXCXUorYeYGWul9z0oe5wgqxx_zofE3B1VT9nRP72tsJ1dL0u8wjy2I12QVzG5HxpWNTIU7Iw3OskRMouTL7w3gYGYS4X_ZWc86YoGuBB8O9D7Mc7zi_HPgbMADH1cN5ynFpagrvkOQTOvEkzKtK1wwfW6VzFrCfc4CeAtSbkkhy00GfdTTGETUcIHJpXmMDTDoIEv6WSwbEYDGfdTTGEToEAYUCFFbhR.; tianshu_app_type=APP_W7XRLU5522DCMMYQRUHV; due=085AAFE1CABC8E0BE9575CF9AF325F154872FC1C5A12B62FAA7ED976E9488C66; JSESSIONID=B23F5B43BB6EEB8CEEB6AE79B907E9E6; isg=BL-_Xw8r6VsdGe9Oaii50ZGtTpNJpBNGXqWs6lGM9W6ZYNziW3zslKczpjCeOOu-";
        String csrfToken = "58c05662-f94a-4129-8c9c-00ab2b2f9171";
        String result = getInstanceSchema(formInstId, cookie, csrfToken);
        System.out.println(result);
    }
}
