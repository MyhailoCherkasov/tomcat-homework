package com.example;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@WebFilter("/time")
public class TimezoneValidateFilter implements Filter {

    private static final Pattern UTC_OFFSET_PATTERN =
            Pattern.compile("^UTC([+-])(\\d{1,2})$");

    @Override
    public void doFilter(
            ServletRequest request,
            ServletResponse response,
            FilterChain chain
    ) throws IOException, ServletException {

        String timezone = request.getParameter("timezone");

        if (timezone != null && !timezone.isBlank()) {
            timezone = normalizeTimezone(timezone);

            if (!isValidTimezone(timezone)) {
                HttpServletResponse httpResponse = (HttpServletResponse) response;

                httpResponse.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                httpResponse.setContentType("text/html; charset=UTF-8");
                httpResponse.getWriter().write("""
                        <!DOCTYPE html>
                        <html>
                        <head>
                            <meta charset="UTF-8">
                            <title>Invalid timezone</title>
                        </head>
                        <body>
                            <h1>Invalid timezone</h1>
                        </body>
                        </html>
                        """);

                return;
            }
        }

        chain.doFilter(request, response);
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
}