package com.ferra13671.cometrenderer.utils;

import org.apiguardian.api.API;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@API(status = API.Status.MAINTAINED, since = "1.9")
public record Mesa3DVersion(String version) {
    public static final Mesa3DVersion NONE = new Mesa3DVersion("-1");

    private static final Pattern MESA_VERSION_PATTERN = Pattern.compile("\\bMesa\\s+(\\d+(?:\\.\\d+)+)", Pattern.CASE_INSENSITIVE);

    public static Mesa3DVersion fromString(String version, String vendor) {
        if (version == null && vendor == null) {
            return NONE;
        }

        String parsed = extractVersion(version);
        if (parsed == null)
            parsed = extractVersion(vendor);

        if (parsed != null)
            return new Mesa3DVersion(parsed);

        return NONE;
    }

    private static String extractVersion(String input) {
        if (input == null || input.isEmpty())
            return null;

        Matcher matcher = MESA_VERSION_PATTERN.matcher(input);
        return matcher.find() ? matcher.group(1) : null;
    }
}
