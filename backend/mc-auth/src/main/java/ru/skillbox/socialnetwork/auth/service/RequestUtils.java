package ru.skillbox.socialnetwork.auth.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class RequestUtils {

    public static String getCurrentToken() {
        HttpServletRequest request =
                ((ServletRequestAttributes) RequestContextHolder
                        .currentRequestAttributes())
                        .getRequest();

        String header = request.getHeader("Authorization");

        return (header != null && header.startsWith("Bearer "))
                ? header.substring(7)
                : null;
    }
}
