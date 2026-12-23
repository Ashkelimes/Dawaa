package com.dawaa.common.trace;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.StringJoiner;

public final class AspectTrace {

    public static final String HEADER_NAME = "X-Aspect-Trace";

    private static final String ATTRIBUTE_NAME =
            AspectTrace.class.getName() + ".entries";

    private AspectTrace() {
    }

    public static void record(String aspect, String outcome) {

        if (!(RequestContextHolder.getRequestAttributes()
                instanceof ServletRequestAttributes attributes)) {
            return;
        }

        HttpServletRequest request = attributes.getRequest();

        StringJoiner entries = getEntries(request);

        entries.add(aspect + ": " + outcome);

        HttpServletResponse response = attributes.getResponse();

        if (response != null && !response.isCommitted()) {
            response.setHeader(HEADER_NAME, entries.toString());
        }
    }

    public static String current() {

        if (!(RequestContextHolder.getRequestAttributes()
                instanceof ServletRequestAttributes attributes)) {
            return "";
        }

        return headerValue(attributes.getRequest());
    }

    static String headerValue(HttpServletRequest request) {

        Object entries = request.getAttribute(ATTRIBUTE_NAME);

        return entries instanceof StringJoiner joiner
                ? joiner.toString()
                : "";
    }

    static void clear(HttpServletRequest request) {
        request.removeAttribute(ATTRIBUTE_NAME);
    }

    private static StringJoiner getEntries(HttpServletRequest request) {

        Object existing = request.getAttribute(ATTRIBUTE_NAME);

        if (existing instanceof StringJoiner joiner) {
            return joiner;
        }

        StringJoiner entries = new StringJoiner(", ");

        request.setAttribute(ATTRIBUTE_NAME, entries);

        return entries;
    }
}
