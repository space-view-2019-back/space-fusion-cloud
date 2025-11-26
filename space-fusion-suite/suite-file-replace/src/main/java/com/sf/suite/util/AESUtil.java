package com.sf.suite.util;

import cn.hutool.core.util.CharsetUtil;
import cn.hutool.crypto.Mode;
import cn.hutool.crypto.Padding;
import cn.hutool.crypto.symmetric.AES;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;

@Slf4j
public class AESUtil {

    private static final AES aes = new AES(Mode.CTS, Padding.PKCS5Padding, "ubel8jpvtczje5x9".getBytes(), "o06gksqda3rwhd02".getBytes());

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
        return content;
    }

    public static String aesCbcNoPaddingEncrypt(String key, String plainText) throws Exception {
        byte[] plainTextBytes = HexUtil.hexToBytes(plainText.toUpperCase());
        byte[] encryptedBytes = aesCbcNoPaddingEncrypt(key, plainTextBytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : encryptedBytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString().toUpperCase();
    }

    public static byte[] aesCbcNoPaddingEncrypt(String key, byte[] plainTextBytes) throws Exception {
        SecretKeySpec keySpec = new SecretKeySpec(HexUtil.hexToBytes(key.toUpperCase()), "AES");
        Cipher cipher = Cipher.getInstance("AES/ECB/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, keySpec);
        return cipher.doFinal(plainTextBytes);
    }

    public static String aesCbcNoPaddingDecrypt(String key, String plainText) throws Exception {
        SecretKeySpec keySpec = new SecretKeySpec(HexUtil.hexToBytes(key.toUpperCase()), "AES");
        byte[] plainTextBytes = HexUtil.hexToBytes(plainText.toUpperCase());
        Cipher cipher = Cipher.getInstance("AES/ECB/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, keySpec);
        byte[] encryptedBytes = cipher.doFinal(plainTextBytes);
        StringBuilder sb = new StringBuilder();
        for (byte b : encryptedBytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString().toUpperCase();
    }


    public static void main(String[] args) {
        System.out.println(AESUtil.decrypt("5326A9C1B78EE3F092C86BD5C8718EB97EE40905580A920807E5DC412B31783A"));
        System.out.println(AESUtil.decrypt("C95BF324882EFEC277D5CC2A4A0E711EB4E4D4151E91BE045B41E3D649C63D2C31ABB66B947BE722BD49A1159EF1C2D6"));
    }


}
