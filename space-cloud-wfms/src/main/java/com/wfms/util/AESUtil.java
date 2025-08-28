package com.wfms.util;

import cn.hutool.core.util.CharsetUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.Mode;
import cn.hutool.crypto.Padding;
import cn.hutool.crypto.symmetric.AES;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AESUtil {

    private static final AES aes = new AES(Mode.CTS, Padding.PKCS5Padding, "ubel6jpvtczje5x9".getBytes(), "o09gksqda3rwhd02".getBytes());

    /**
     * 加密
     *
     * @param content
     * @return
     */
    public static String encrypt(String content) {
        return aes.encryptHex(content).toUpperCase();
    }

    /**
     * 解密
     *
     * @param content
     * @return
     */
    public static String decrypt(String content) {
        try {
            return aes.decryptStr(content, CharsetUtil.CHARSET_UTF_8);
        } catch (Exception e) {
            log.info("解密错误，原字符串返回 {}", content);
        }
        return StrUtil.EMPTY;
    }

}
