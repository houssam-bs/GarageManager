package com.garagemanager.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;

/** Affichage des montants en dirhams (maquette : "[MONTANT] DH"). */
public final class Money {
    private Money() {}

    public static String format(BigDecimal amount) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.FRANCE);
        nf.setMinimumFractionDigits(2);
        nf.setMaximumFractionDigits(2);
        return nf.format(amount == null ? BigDecimal.ZERO : amount) + " DH";
    }
}
