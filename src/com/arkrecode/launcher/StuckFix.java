package com.arkrecode.launcher;

public class StuckFix {
    public static volatile boolean USER_STOPPED = false;
    public static volatile boolean ADOPTED_MOCK = false;
    public static volatile boolean ADOPTED_PANEL = false;
    public static volatile boolean BULLETIN_SEEN = false;
    public static volatile long BULLETIN_AT = 0L;
    public static volatile int BULLETIN_COUNT = 0;
    public static volatile String CLIENT_STATE = "standalone";

    public static void clearAdopted() {
        ADOPTED_MOCK = false;
        ADOPTED_PANEL = false;
    }

    public static void markUserStopped(boolean z) {
        USER_STOPPED = z;
    }

    public static boolean userStopped() {
        return USER_STOPPED;
    }

    public static int adoptedMask() {
        return 0;
    }

    public static boolean onBindFailed(int port, String err) {
        return false;
    }

    public static void noteBulletin() {
        BULLETIN_SEEN = true;
        BULLETIN_AT = System.currentTimeMillis();
        BULLETIN_COUNT++;
    }

    public static String statusSuffix() {
        return "";
    }
}
