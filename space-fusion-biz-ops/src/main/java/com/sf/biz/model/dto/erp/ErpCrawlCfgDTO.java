package com.sf.biz.model.dto.erp;

import lombok.Data;

import java.io.Serializable;

/**
 * <p>
 * ERP 爬取配置（字典表对象类字典值）
 * </p>
 * <pre>
 * {
 *     "requestUrl": "http://127.0.0.1:3010/inner/erp/getRequestHeaders",
 *     "baseUrl": "https://10.67.232.19"
 * }
 * </pre>
 *
 * @author Wh
 * @since 2026-11-23
 */
@Data
public class ErpCrawlCfgDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ERP 请求地址（内部服务地址，POST 后返回 ERP 登录态 Cookie），必填
     */
    private String requestUrl;

    /**
     * ERP 服务地址（单据列表接口 host），为空时使用默认地址
     */
    private String baseUrl;

}
