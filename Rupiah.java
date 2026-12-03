package main.java.model;

import java.text.NumberFormat;
import java.util.Locale;

// Format angka gaya Indonesia: 430100 -> 430.100
public class Rupiah {
    private static final NumberFormat NF = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"));
    static {
        NF.setMaximumFractionDigits(0);
    }

    public static String format(double x) {
        return NF.format(x);
    }
}
