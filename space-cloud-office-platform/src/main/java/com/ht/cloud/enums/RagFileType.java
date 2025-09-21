package com.ht.cloud.enums;

public enum RagFileType {
    PDF("pdf"),
    DOC("doc"),
    AURAL("audio"),
    VISUAL("image"),
    SUPPORT("support"),
    OTHER("other");

    private final String value;

    RagFileType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }
}
