package com.example.bankcards.util;

public class CardNumberUtil {

    public static String maskCardNumber(String number) {
        if (number == null || number.length() < 4) {
            throw new NullPointerException();
        }
        String last4 = number.substring(number.length() - 4);
        return "**** **** **** " + last4;
    }
}
