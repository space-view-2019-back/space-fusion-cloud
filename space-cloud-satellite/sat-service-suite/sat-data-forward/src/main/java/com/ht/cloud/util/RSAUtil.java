package com.ht.cloud.util;

import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.crypto.asymmetric.KeyType;
import cn.hutool.crypto.asymmetric.RSA;

import java.nio.charset.StandardCharsets;

/**
 * @program: sat-manager-cloud
 * @description: RSA算法工具类
 * @author: JiachengLai
 * @create: 2022-06-14
 **/

public class RSAUtil extends RSA {

    /**
     * 提取PKCS#8文件中的密钥
     */
    public static String extractPKCS8(String content) {
        return content.replace("-----BEGIN PUBLIC KEY-----", "")
                .replace("-----END PUBLIC KEY-----", "")
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\r\n", "");
    }

    /**
     * 使用“公钥”对数据进行加密
     *
     * @param data   待加密数据
     * @param pubKey 公钥
     * @return 加密数据的二进制字符串
     */
    public static String encryptToBin(String data, String pubKey) {
        RSA rsa = new RSA(null, pubKey);
        byte[] encrypt = rsa.encrypt(data, KeyType.PublicKey);
        return ByteUtil.toBin(encrypt);
    }

    /**
     * 使用“私钥”对数据进行解密
     *
     * @param data   待解密数据(二进制)
     * @param priKey 私钥
     * @return 解密数据的二进制字符串
     */
    public static String decryptByBin(String data, String priKey) {
        RSA rsa = new RSA(priKey, null);
        byte[] decrypt = rsa.decrypt(HexUtil.binToBytes(data), KeyType.PrivateKey);
        return new String(decrypt, StandardCharsets.UTF_8);
    }

    public static void main(String[] args) {
        String encryptBin = RSAUtil.encryptToBin("TEST123456", "MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQDr+0Q9zYVAp1oY/mUs8oR/QzkDrW1T9TtYr9DhWgCgaTyWi8TMzfPZaabi1M43CWY3ZyulgC7VSIvdgTS2rf63bgxx+ccED2+5LAupVUO7XovbOpjyiSEcfj7lrytx/oH+F2NhVUbJ3+jevxFDrBnQdnA2LW7QrxiH1n3j8JXvlQIDAQAB");
        String decrypt = RSAUtil.decryptByBin(encryptBin, "MIICdQIBADANBgkqhkiG9w0BAQEFAASCAl8wggJbAgEAAoGBAOv7RD3NhUCnWhj+ZSzyhH9DOQOtbVP1O1iv0OFaAKBpPJaLxMzN89lppuLUzjcJZjdnK6WALtVIi92BNLat/rduDHH5xwQPb7ksC6lVQ7tei9s6mPKJIRx+PuWvK3H+gf4XY2FVRsnf6N6/EUOsGdB2cDYtbtCvGIfWfePwle+VAgMBAAECgYA2NJtyTtlDBq4Ne7Il5vdEfF6GV7n7RSOCtbAXc6MdNc8zDZwBJ3XSBRDOne9YeRI/u7Us6QrY9zcZhGplZAZUDzrq6uPFnwes9synyvRa5uvhnoXpdCCWv70jSLA6dvnjCfy0ZZ0G32S/J2KjzJ14TbAy+08D1ZsLile9Cq9JqQJBAP36nLol1lvDL0Tk5wqeVg4hdgJCdwtXrmXUHBZvG3Hu7CAgNLrmBzwVkbh9ckFzz6OKSVZi/qqU7Ez74SpZyUMCQQDt2/3CQPP4wxaHp8CQTEFx5ywTLADQOoBaiUciQAI3M3/SvTLjv8//w2iSgHIYwzypze+jJUZtJpF69qUIe4pHAkBKJ6UhGLEYw8mGZQssZ4SaxZxOFpfpgOVTp/W3eyNZRbg9vQmIVGdiXK3aXw5AHA9RIaw+A9N1fNvtslFQ6zw/AkB3avZ4+3FBmHiMPN2B1Lcav4wyR+pUoLpmOfu7p1U1b6aiIBkXnOqJpwquWsxtwD+JpPnF9+Xm0PFDQedTXerrAkAjRSPrjS3bBu7IvjHYyRYgwZM1oPjwNkn+2yBnZEf2OgXxpiOzMx8Ymm7UVomhsOX/4fWLvMOKNnuTLToQJqS7");


        String str = ResourceUtil.readUtf8Str("pub.key");
        String pubKeyFileContent = ResourceUtil.readUtf8Str("pub.key");
        String pubKey = extractPKCS8(pubKeyFileContent);
    }
}
