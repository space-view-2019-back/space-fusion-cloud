package com.ht.cloud.utils;

public class IPChecker {
    public static boolean isValidIP(String ip) {
        return ip.matches("^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$");
    }
}
