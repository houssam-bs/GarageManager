package com.garagemanager.util;

import java.util.function.BiConsumer;

/** Navigation entre pages de la coquille principale, avec un parametre optionnel. */
public final class Router {
    private static BiConsumer<String, Object> handler;
    private static Object pendingParam;

    private Router() {}

    public static void setHandler(BiConsumer<String, Object> h) { handler = h; }

    public static void goTo(String pageKey, Object param) {
        if (handler != null) handler.accept(pageKey, param);
    }

    public static void setParam(Object p) { pendingParam = p; }

    /** Lit puis efface le parametre destine a la page en cours de chargement. */
    public static Object takeParam() {
        Object p = pendingParam;
        pendingParam = null;
        return p;
    }
}
