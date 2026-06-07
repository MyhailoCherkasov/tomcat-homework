package com.example;

import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.templatemode.TemplateMode;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@WebServlet("/time")
public class TimeServlet extends HttpServlet {

    private static final String LAST_TIMEZONE_COOKIE = "lastTimezone";

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final Pattern UTC_OFFSET_PATTERN =
            Pattern.compile("^UTC([+-])(\\d{1,2})$");

    private final TemplateEngine templateEngine = createTemplateEngine();

    private static TemplateEngine createTemplateEngine() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();

        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");

        TemplateEngine engine = new TemplateEngine();
        engine.setTemplateResolver(resolver);

        return engine;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String timezoneFromQuery = request.getParameter("timezone");
        String timezone;

        if (timezoneFromQuery != null && !timezoneFromQuery.isBlank()) {
            timezone = normalizeTimezone(timezoneFromQuery);
            saveLastTimezoneCookie(response, timezone);
        } else {
            timezone = getLastTimezoneFromCookie(request).orElse("UTC");

            if (!isValidTimezone(timezone)) {
                timezone = "UTC";
            }
        }

        ZoneId zoneId = resolveZoneId(timezone);

        String currentTime = ZonedDateTime.now(zoneId).format(FORMATTER);

        Context context = new Context();
        context.setVariable("currentTime", currentTime);
        context.setVariable("timezone", timezone);

        response.setContentType("text/html; charset=UTF-8");

        templateEngine.process("time", context, response.getWriter());
    }

    private void saveLastTimezoneCookie(HttpServletResponse response, String timezone) {
        String encodedTimezone = URLEncoder.encode(timezone, StandardCharsets.UTF_8);

        Cookie cookie = new Cookie(LAST_TIMEZONE_COOKIE, encodedTimezone);
        cookie.setPath("/");
        cookie.setMaxAge(60 * 60 * 24 * 30);

        response.addCookie(cookie);
    }

    private Optional<String> getLastTimezoneFromCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();

        if (cookies == null) {
            return Optional.empty();
        }

        for (Cookie cookie : cookies) {
            if (LAST_TIMEZONE_COOKIE.equals(cookie.getName())) {
                String decodedTimezone = URLDecoder.decode(cookie.getValue(), StandardCharsets.UTF_8);
                return Optional.of(decodedTimezone);
            }
        }

        return Optional.empty();
    }

    private String normalizeTimezone(String timezone) {
        timezone = timezone.trim();

        if (timezone.startsWith("UTC ")) {
            timezone = timezone.replace("UTC ", "UTC+");
        }

        return timezone;
    }

    private boolean isValidTimezone(String timezone) {
        if ("UTC".equals(timezone)) {
            return true;
        }

        Matcher matcher = UTC_OFFSET_PATTERN.matcher(timezone);

        if (matcher.matches()) {
            int hours = Integer.parseInt(matcher.group(2));
            return hours <= 18;
        }

        try {
            ZoneId.of(timezone);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private ZoneId resolveZoneId(String timezone) {
        if ("UTC".equals(timezone)) {
            return ZoneOffset.UTC;
        }

        Matcher matcher = UTC_OFFSET_PATTERN.matcher(timezone);

        if (matcher.matches()) {
            String sign = matcher.group(1);
            int hours = Integer.parseInt(matcher.group(2));

            return ZoneOffset.of(String.format("%s%02d:00", sign, hours));
        }

        return ZoneId.of(timezone);
    }
}