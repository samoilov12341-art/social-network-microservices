package ru.skillbox.socialnetwork.auth.service;

import java.util.concurrent.ThreadLocalRandom;

public class RandomUtil {
    private static final String CHARS =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private RandomUtil() {
    }

    public static String generateCode(int length) {
        StringBuilder sb = new StringBuilder();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < length; i++) {
            sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return sb.toString();
    }
}