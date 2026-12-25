package com.arkrecode.launcher;

public class LangUi {
    public static String LANG = "en";

    public static int idx() {
        return 0;
    }

    public static String t(String s) {
        return s == null ? "" : s;
    }

    public static String panelUrl() {
        return "http://127.0.0.1:8300/";
    }
}
