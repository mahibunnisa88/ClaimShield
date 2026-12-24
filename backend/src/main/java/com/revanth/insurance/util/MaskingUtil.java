package com.revanth.insurance.util;

/** Hides sensitive values, keeping only the last 4 characters. */
public final class MaskingUtil {

    private MaskingUtil() {
    }

    public static String mask(String value) {
        if (value == null) {
            return null;
        }
        if (value.length() <= 4) {
            return "****";
        }
        int hidden = value.length() - 4;
        return "*".repeat(hidden) + value.substring(hidden);
    }
}
