package com.garagemanager.util;

import javafx.scene.Scene;

/** Session-wide application theme. */
public final class ThemeManager {
    private static boolean dark = true;

    private ThemeManager() {}

    public static boolean isDark() { return dark; }

    public static void apply(Scene scene) {
        if (scene == null || scene.getRoot() == null) return;
        var styles = scene.getRoot().getStyleClass();
        styles.removeAll("root-dark", "root-light");
        styles.add(dark ? "root-dark" : "root-light");
    }

    public static void toggle(Scene scene) {
        dark = !dark;
        apply(scene);
    }
}
