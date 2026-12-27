package com.devtools.service;

import com.devtools.exception.ToolException;
import com.devtools.model.Dtos.JwtResult;
import com.devtools.model.Dtos.TimestampResult;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.core.util.Separators;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;

@Service
public class ToolService {
    private static final Pattern BASE64_CHARS = Pattern.compile("^[A-Za-z0-9+/]*={0,2}$");
    private static final Pattern NUMERIC = Pattern.compile("^-?\\d+(\\.\\d+)?$");
    private static final Map<String, String> HASHES =
            Map.of("md5", "MD5", "sha1", "SHA-1", "sha256", "SHA-256", "sha512", "SHA-512");
    private static final DateTimeFormatter ISO_MILLIS =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter UTC_TEXT =
            DateTimeFormatter.RFC_1123_DATE_TIME.withZone(ZoneOffset.UTC);

    private final ObjectMapper mapper =
            new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    // ---------- JSON ----------
    public String formatJson(String input, Integer indent, boolean minify, boolean sortKeys) {
        Object parsed;
        try {
            parsed = mapper.readValue(input, Object.class);
        } catch (JsonProcessingException e) {
            throw new ToolException("Invalid JSON: " + e.getOriginalMessage());
        }
        try {
            var writer = sortKeys
                    ? mapper.writer().with(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                    : mapper.writer();
            if (!minify) {
                int spaces = Math.min(Math.max(indent == null ? 2 : indent, 1), 8);
                var indenter = new DefaultIndenter(" ".repeat(spaces), "\n");
                var printer = new DefaultPrettyPrinter()
                        .withSeparators(Separators.createDefaultInstance()
                                .withObjectFieldValueSpacing(Separators.Spacing.AFTER)
                                .withObjectEmptySeparator("")
                                .withArrayEmptySeparator(""));
                printer.indentObjectsWith(indenter);
                printer.indentArraysWith(indenter);
                writer = writer.with(printer);
            }
            return writer.writeValueAsString(parsed);
        } catch (JsonProcessingException e) {
            throw new ToolException("Could not format JSON: " + e.getOriginalMessage());
        }
    }

    // ---------- Base64 ----------
    public String base64(String input, String mode, boolean urlSafe) {
        if ("encode".equals(mode) || mode == null) {
            byte[] bytes = input.getBytes(StandardCharsets.UTF_8);
            return urlSafe
                    ? Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
                    : Base64.getEncoder().encodeToString(bytes);
        }
        if ("decode".equals(mode)) {
            String s = input.replaceAll("\\s+", "").replace('-', '+').replace('_', '/');
            if (!BASE64_CHARS.matcher(s).matches()) throw new ToolException("Input is not valid Base64");
            s = s.replaceAll("=+$", "");
            if (s.length() % 4 == 1) throw new ToolException("Input is not valid Base64");
            s = s + "=".repeat((4 - s.length() % 4) % 4);
            return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8);
        }
        throw new ToolException("\"mode\" must be \"encode\" or \"decode\"");
    }

    // ---------- URL encode / decode ----------
    public String url(String input, String mode) {
        if ("encode".equals(mode) || mode == null) {
            return URLEncoder.encode(input, StandardCharsets.UTF_8)
                    .replace("+", "%20").replace("%21", "!").replace("%27", "'")
                    .replace("%28", "(").replace("%29", ")").replace("%7E", "~");
        }
        if ("decode".equals(mode)) {
            try {
                return URLDecoder.decode(input, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                throw new ToolException("Input is not valid for URL decoding");
            }
        }
        throw new ToolException("\"mode\" must be \"encode\" or \"decode\"");
    }

    // ---------- Hash ----------
    public String hash(String input, String algorithm) {
        String key = algorithm == null ? "sha256" : algorithm;
        String javaName = HASHES.get(key);
        if (javaName == null) throw new ToolException("\"algorithm\" must be one of md5, sha1, sha256, sha512");
        try {
            byte[] digest = MessageDigest.getInstance(javaName).digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    // ---------- JWT (no signature verification) ----------
    public JwtResult decodeJwt(String token) {
        String[] parts = token.trim().split("\\.", -1);
        if (parts.length != 3) throw new ToolException("A JWT must have 3 dot-separated parts");
        Map<String, Object> header = decodePart(parts[0]);
        Map<String, Object> payload = decodePart(parts[1]);
        String expiresAt = null;
        Boolean expired = null;
        if (payload.get("exp") instanceof Number exp) {
            long millis = exp.longValue() * 1000;
            expiresAt = ISO_MILLIS.format(Instant.ofEpochMilli(millis));
            expired = millis < System.currentTimeMillis();
        }
        return new JwtResult(header, payload, parts[2], expiresAt, expired);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> decodePart(String part) {
        try {
            byte[] json = Base64.getUrlDecoder().decode(part);
            return mapper.readValue(json, Map.class);
        } catch (Exception e) {
            throw new ToolException("JWT header/payload is not valid Base64URL-encoded JSON");
        }
    }

    // ---------- UUID ----------
    public String uuids(Integer count) {
        int n = Math.min(Math.max(count == null ? 1 : count, 1), 50);
        List<String> list = IntStream.range(0, n).mapToObj(i -> UUID.randomUUID().toString()).toList();
        return list.stream().collect(Collectors.joining("\n"));
    }

    // ---------- Timestamp ----------
    public TimestampResult timestamp(String value) {
        Instant instant;
        if (value == null || value.isBlank()) {
            instant = Instant.now();
        } else {
            String raw = value.trim();
            if (NUMERIC.matcher(raw).matches()) {
                double num = Double.parseDouble(raw);
                instant = Instant.ofEpochMilli((long) (Math.abs(num) > 1e11 ? num : num * 1000));
            } else {
                instant = parseDate(raw);
            }
        }
        long ms = instant.toEpochMilli();
        return new TimestampResult(ISO_MILLIS.format(instant), UTC_TEXT.format(instant), Math.floorDiv(ms, 1000L), ms);
    }

    private Instant parseDate(String raw) {
        try {
            return OffsetDateTime.parse(raw).toInstant();
        } catch (DateTimeParseException ignored) { /* try next format */ }
        try {
            return LocalDateTime.parse(raw).toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException ignored) { /* try next format */ }
        try {
            return LocalDate.parse(raw).atStartOfDay().toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException e) {
            throw new ToolException("Unrecognised timestamp or date");
        }
    }
}
