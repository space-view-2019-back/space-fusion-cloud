package com.ht.cloud.utils;

import com.sf.core.utils.HexUtil;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

public class AitDecryptUtil {

    // 密钥和IV，必须与前端保持一致
    private static final String SECRET_KEY = "LNScascSecretKey";

    // 加密算法/模式/填充方式
    // 注意：Java中 PKCS7Padding 通常用 PKCS5Padding 表示，对于16字节块的AES，二者等价
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";
    private static final String ALGORITHM = "AES";

    /**
     * AES/CBC/PKCS7 加密
     * @param plaintext 要加密的明文
     * @return Base64编码的密文
     * @throws Exception 加密异常
     */
    public static String encrypt(String plaintext) throws Exception {
        // 1. 将密钥和IV字符串转换为字节数组 (使用UTF-8编码)
        byte[] keyBytes = SECRET_KEY.getBytes(StandardCharsets.UTF_8);
        byte[] ivBytes = SECRET_KEY.getBytes(StandardCharsets.UTF_8);

        // 2. 创建密钥规范 (SecretKeySpec)
        SecretKeySpec secretKeySpec = new SecretKeySpec(keyBytes, ALGORITHM);

        // 3. 创建IV规范 (IvParameterSpec)
        IvParameterSpec ivParameterSpec = new IvParameterSpec(ivBytes);

        // 4. 获取Cipher实例
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);

        // 5. 初始化Cipher为加密模式
        cipher.init(Cipher.ENCRYPT_MODE, secretKeySpec, ivParameterSpec);

        // 6. 执行加密操作
        byte[] encryptedBytes = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        // 7. 将加密后的字节数组进行Base64编码
        return Base64.getEncoder().encodeToString(encryptedBytes);
    }

    /**
     * AES/CBC/PKCS7 解密
     * @param base64Ciphertext Base64编码的密文
     * @return 解密后的明文
     * @throws Exception 解密异常
     */
    public static String decrypt(String base64Ciphertext) throws Exception {
        // 1. 将密钥和IV字符串转换为字节数组
        byte[] keyBytes = SECRET_KEY.getBytes(StandardCharsets.UTF_8);
        byte[] ivBytes = SECRET_KEY.getBytes(StandardCharsets.UTF_8);

        // 2. 创建密钥和IV规范
        SecretKeySpec secretKeySpec = new SecretKeySpec(keyBytes, ALGORITHM);
        IvParameterSpec ivParameterSpec = new IvParameterSpec(ivBytes);

        // 3. 获取Cipher实例
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);

        // 4. 初始化Cipher为解密模式
        cipher.init(Cipher.DECRYPT_MODE, secretKeySpec, ivParameterSpec);

        // 5. 将Base64密文解码为字节数组
        byte[] encryptedBytes = Base64.getDecoder().decode(base64Ciphertext);

        // 6. 执行解密操作
        byte[] decryptedBytes = cipher.doFinal(encryptedBytes);

        // 7. 将解密后的字节数组转换为字符串
        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }


    public static void main(String[] args) {
        try {
            String originalText = "pass@word1";
            String expectedCiphertext = "78j+0OYbaSq4KNI01epuKw==";

            System.out.println("原文: " + originalText);
            System.out.println("----------------------------------------");

            // --- 加密测试 ---
            String encryptedText = encrypt(originalText);
            System.out.println("Java 加密结果: " + encryptedText);
            System.out.println("前端 加密结果: " + expectedCiphertext);
            System.out.println("加密结果是否一致: " + expectedCiphertext.equals(encryptedText));

            System.out.println("----------------------------------------");

            // --- 解密测试 ---
            String decryptedText = decrypt(expectedCiphertext);
            System.out.println("解密密文: " + expectedCiphertext);
            System.out.println("Java 解密结果: " + decryptedText);
            System.out.println("解密结果是否正确: " + originalText.equals(decryptedText));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
