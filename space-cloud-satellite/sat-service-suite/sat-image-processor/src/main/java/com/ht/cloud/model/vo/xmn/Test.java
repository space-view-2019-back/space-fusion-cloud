package com.ht.cloud.model.vo.xmn;


import cn.hutool.extra.ssh.JschUtil;
import cn.hutool.extra.ssh.Sftp;
import com.jcraft.jsch.Session;

public class Test {
    static String HOST = "159.226.186.156", PORT = "58999", USERNAME = "nscfree", PASSWORD = "nsc123qwe";

    public static void main(String[] args) {
        Session session = JschUtil.createSession(HOST, Integer.valueOf(PORT), USERNAME, PASSWORD);
        Sftp ftp = JschUtil.createSftp(session);
    }
}
