package com.garagemanager.util;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/** Regles de saisie. Chaque methode renvoie un message d'erreur, ou null si tout est valide. */
public final class Validators {
    private static final Pattern PHONE = Pattern.compile("^[+0-9 ().-]{6,20}$");
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PLATE = Pattern.compile("^[A-Z0-9][A-Z0-9 -]{1,18}[A-Z0-9]$");

    private Validators() {}

    public static String blankToNull(String s) {
        return s == null || s.trim().isEmpty() ? null : s.trim();
    }

    /** Plaque en majuscules, espaces multiples reduits. */
    public static String normalizePlate(String s) {
        return s == null ? "" : s.trim().toUpperCase().replaceAll("\\s+", " ");
    }

    public static String client(String fullName, String phone, String email) {
        if (blankToNull(fullName) == null) return "Le nom du client est obligatoire.";
        if (fullName.trim().length() > 100) return "Le nom est trop long (100 caractères max).";
        if (blankToNull(phone) != null && !PHONE.matcher(phone.trim()).matches())
            return "Téléphone invalide (chiffres, espaces, + - . ( ) ; 6 à 20 caractères).";
        if (blankToNull(email) != null && !EMAIL.matcher(email.trim()).matches())
            return "Adresse email invalide.";
        return null;
    }

    public static String vehicle(int clientId, String plate, String brand, String model, String mileageText) {
        if (clientId <= 0) return "Choisissez le client propriétaire.";
        if (!PLATE.matcher(normalizePlate(plate)).matches())
            return "Plaque invalide (3 à 20 caractères : lettres, chiffres, espace ou tiret).";
        if (blankToNull(brand) == null) return "La marque est obligatoire.";
        if (blankToNull(model) == null) return "Le modèle est obligatoire.";
        if (mileageText != null && !mileageText.trim().isEmpty()) {
            try {
                if (Integer.parseInt(mileageText.trim()) < 0) return "Le kilométrage ne peut pas être négatif.";
            } catch (NumberFormatException e) {
                return "Kilométrage invalide (nombre entier, ex. 125000).";
            }
        }
        return null;
    }

    // ---- Pieces (etape 4) ----
    private static final Pattern REFERENCE = Pattern.compile("^[A-Z0-9][A-Z0-9._/-]{0,29}$");
    private static final BigDecimal MAX_PRICE = new BigDecimal("99999999.99"); // NUMERIC(10,2)

    /** Reference en majuscules, espaces remplaces par des tirets ("ref 001" -> "REF-001"). */
    public static String normalizeReference(String s) {
        return s == null ? "" : s.trim().toUpperCase().replaceAll("\\s+", "-");
    }

    /** Accepte "12,5", "12.50", "1 250,00". Leve NumberFormatException si invalide ou negatif. */
    public static BigDecimal parsePrice(String s) {
        if (s == null) throw new NumberFormatException("vide");
        String t = s.replaceAll("[\\s\\u00A0\\u202F]", "").replace(',', '.');
        BigDecimal v = new BigDecimal(t);
        if (v.signum() < 0 || v.scale() > 2 || v.compareTo(MAX_PRICE) > 0) throw new NumberFormatException("hors limites");
        return v;
    }

    public static String part(String reference, String name, String priceText, String quantityText, String thresholdText) {
        if (!REFERENCE.matcher(normalizeReference(reference)).matches())
            return "Référence invalide (1 à 30 caractères : lettres, chiffres, . _ / -).";
        if (blankToNull(name) == null) return "Le nom de la pièce est obligatoire.";
        if (name.trim().length() > 100) return "Le nom est trop long (100 caractères max).";
        if (blankToNull(priceText) == null) return "Le prix est obligatoire.";
        try {
            parsePrice(priceText);
        } catch (NumberFormatException e) {
            return "Prix invalide (nombre positif, 2 décimales max, ex. 45,50).";
        }
        if (!isNonNegativeInt(quantityText)) return "Quantité invalide (nombre entier positif ou zéro).";
        if (!isNonNegativeInt(thresholdText)) return "Seuil minimal invalide (nombre entier positif ou zéro).";
        return null;
    }

    /** Vide = 0 (valide) ; sinon entier >= 0. */
    private static boolean isNonNegativeInt(String s) {
        if (blankToNull(s) == null) return true;
        try {
            return Integer.parseInt(s.trim()) >= 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // ---- Comptes (cahier des charges, section 6) ----

    /** Mot de passe personnel : 8 caracteres minimum, au moins une lettre et un chiffre. */
    public static String password(String password, String confirmation) {
        if (password == null || password.length() < 8) return "Le mot de passe doit contenir au moins 8 caractères.";
        if (password.length() > 72) return "Le mot de passe est trop long (72 caractères maximum).";
        boolean letter = password.chars().anyMatch(Character::isLetter);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        if (!letter || !digit) return "Le mot de passe doit contenir au moins une lettre et un chiffre.";
        if (confirmation != null && !password.equals(confirmation)) return "Les deux mots de passe ne correspondent pas.";
        return null;
    }

    public static String user(String fullName, String email) {
        if (blankToNull(fullName) == null) return "Le nom est obligatoire.";
        if (fullName.trim().length() > 100) return "Le nom est trop long (100 caractères maximum).";
        if (blankToNull(email) == null) return "L'adresse email est obligatoire (elle sert d'identifiant).";
        if (email.trim().length() > 150 || !EMAIL.matcher(email.trim()).matches()) return "Adresse email invalide.";
        return null;
    }
}
