package com.sf.biz.model.dto.erp;

import lombok.Data;

import java.io.Serializable;

/**
 * <p>
 * ERP 内部服务返回的登录态 Cookie
 * </p>
 * <pre>
 * {
 *     "code": 0,
 *     "data": "stored_company=97306; stored_iworker=...; iworker_mobile=13827469857"
 * }
 * </pre>
 *
 * @author Wh
 * @since 2026-11-23
 */
@Data
public class ErpCookieDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 返回码，0 表示成功
     */
    private Integer code;

    /**
     * Cookie 报文
     */
    private String data;

    /**
     * 返回信息
     */
    private String message;

}
