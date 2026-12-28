package com.splitscreen;

/**
 * The second (controller) game is started with these system properties.
 * In the first game they are all absent.
 */
public final class Guest {
    public static final boolean ACTIVE = Boolean.getBoolean("splitscreen.guest");
    public static final String NAME = System.getProperty("splitscreen.name", "");
    public static final String SKIN = System.getProperty("splitscreen.skin", "");
    public static final boolean SLIM = Boolean.getBoolean("splitscreen.slim");
    public static final boolean TOP_BOTTOM = Boolean.getBoolean("splitscreen.topBottom");

    private Guest() {
    }
}
