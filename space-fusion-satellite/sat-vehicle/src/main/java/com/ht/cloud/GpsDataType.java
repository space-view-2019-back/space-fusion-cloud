package com.ht.cloud;

public enum GpsDataType {
    /** 1字节无符号整数 (BYTE, 0-255) */
    BYTE,

    /** 2字节无符号整数，大端序 (WORD, 0-65535) */
    WORD,

    /** 4字节无符号整数，大端序 (DWORD, 0-4294967295) */
    DWORD,

    /** BCD编码（如时间：YY-MM-DD-hh-mm-ss） */
    BCD,

    /** 字符串（GBK或UTF-8编码） */
    STRING,

    /** 原始字节数组 */
    BYTES
}
