package com.team21.uber.api_gateway.filter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import java.util.*;

public class CorrelationRequestWrapper extends HttpServletRequestWrapper {

    private final String correlationId;

    public CorrelationRequestWrapper(HttpServletRequest request, String correlationId) {
        super(request);
        this.correlationId = correlationId;
    }

    @Override
    public String getHeader(String name) {
        if ("X-Correlation-ID".equalsIgnoreCase(name)) return correlationId;
        return super.getHeader(name);
    }

    @Override
    public Enumeration<String> getHeaderNames() {
        Set<String> names = new HashSet<>();
        Enumeration<String> original = super.getHeaderNames();
        while (original.hasMoreElements()) names.add(original.nextElement());
        names.add("X-Correlation-ID");
        return Collections.enumeration(names);
    }
}