package com.devtools;

import static org.junit.jupiter.api.Assertions.*;

import com.devtools.exception.ToolException;
import com.devtools.model.Dtos.JwtResult;
import com.devtools.model.Dtos.SubnetResult;
import com.devtools.service.SubnetService;
import com.devtools.service.ToolService;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ToolServiceTest {
    private final ToolService tools = new ToolService();
    private final SubnetService subnets = new SubnetService();

    @Test
    void jsonFormatsMinifiesSortsAndRejectsInvalid() {
        assertEquals("{\"a\":2,\"b\":1}", tools.formatJson("{\"b\":1,\"a\":2}", null, true, true));
        assertEquals("{\n    \"a\": 1\n}", tools.formatJson("{\"a\":1}", 4, false, false));
        assertEquals("{\n  \"a\": {},\n  \"b\": []\n}", tools.formatJson("{\"a\":{},\"b\":[]}", null, false, false));
        assertThrows(ToolException.class, () -> tools.formatJson("{a:1}", null, false, false));
        assertThrows(ToolException.class, () -> tools.formatJson("{} extra", null, false, false));
    }

    @Test
    void base64RoundTripUrlSafeAndInvalid() {
        assertEquals("aMOpbGxvPz4=", tools.base64("héllo?>", "encode", false));
        assertEquals("héllo?>", tools.base64("aMOpbGxvPz4=", "decode", false));
        assertEquals("aMOpbGxvPz4", tools.base64("héllo?>", "encode", true));
        assertEquals("héllo?>", tools.base64("aMOpbGxvPz4", "decode", false));
        assertThrows(ToolException.class, () -> tools.base64("***", "decode", false));
        assertThrows(ToolException.class, () -> tools.base64("abc", "other", false));
    }

    @Test
    void subnetCalculation() {
        SubnetResult r = subnets.calculate("192.168.1.130/26", null);
        assertEquals("192.168.1.128", r.network());
        assertEquals("192.168.1.191", r.broadcast());
        assertEquals("255.255.255.192", r.netmask());
        assertEquals("0.0.0.63", r.wildcard());
        assertEquals("192.168.1.129", r.firstHost());
        assertEquals("192.168.1.190", r.lastHost());
        assertEquals(62, r.usableHosts());
        assertEquals("11111111.11111111.11111111.11000000", r.binaryMask());
        assertEquals("C", r.ipClass());
        assertTrue(r.privateAddress());
        assertNull(r.subnets());
    }

    @Test
    void subnetEdgeCasesAndSplitting() {
        assertEquals(4294967296L, subnets.calculate("0.0.0.0/0", null).totalAddresses());
        assertEquals(1, subnets.calculate("10.0.0.1/32", null).usableHosts());
        assertEquals(2, subnets.calculate("10.0.0.0/31", null).usableHosts());
        assertTrue(subnets.calculate("172.16.0.1/12", null).privateAddress());
        assertFalse(subnets.calculate("172.32.0.1/12", null).privateAddress());
        List<String> split = subnets.calculate("10.0.0.0/24", 26).subnets().stream().map(s -> s.cidr()).toList();
        assertEquals(List.of("10.0.0.0/26", "10.0.0.64/26", "10.0.0.128/26", "10.0.0.192/26"), split);
        assertThrows(ToolException.class, () -> subnets.calculate("10.0.0.0/33", null));
        assertThrows(ToolException.class, () -> subnets.calculate("300.0.0.0/8", null));
        assertThrows(ToolException.class, () -> subnets.calculate("10.0.0.0/8", 30));
    }

    @Test
    void hashUrlUuidTimestampAndJwt() {
        assertEquals("900150983cd24fb0d6963f7d28e17f72", tools.hash("abc", "md5"));
        assertEquals("a%20b%26c", tools.url("a b&c", "encode"));
        assertEquals("a b&c", tools.url("a%20b%26c", "decode"));
        assertEquals(3, tools.uuids(3).split("\n").length);
        assertEquals("1970-01-01T00:00:00.000Z", tools.timestamp("0").iso());
        assertEquals(1_700_000_000L, tools.timestamp("2023-11-14T22:13:20Z").unixSeconds());

        String header = b64("{\"alg\":\"HS256\"}");
        String payload = b64("{\"sub\":\"1\",\"exp\":1}");
        JwtResult jwt = tools.decodeJwt(header + "." + payload + ".sig");
        assertEquals("1", jwt.payload().get("sub"));
        assertEquals(Boolean.TRUE, jwt.expired());
        assertThrows(ToolException.class, () -> tools.decodeJwt("only.two"));
    }

    @Test
    void rejectsBadInputsAndClampsLimits() {
        assertThrows(ToolException.class, () -> tools.hash("abc", "crc32"));
        assertThrows(ToolException.class, () -> tools.url("%zz", "decode"));
        assertThrows(ToolException.class, () -> tools.timestamp("not a date"));
        assertThrows(ToolException.class, () -> tools.decodeJwt("a.b.c"));
        assertEquals(50, tools.uuids(1000).split("\n").length);
        assertEquals(1, tools.uuids(-5).split("\n").length);
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", tools.hash("", "sha256"));
    }

    @Test
    void jwtWithoutExpiryHasNoExpiredFlag() {
        String token = b64("{\"alg\":\"none\"}") + "." + b64("{\"sub\":\"x\"}") + ".";
        JwtResult jwt = tools.decodeJwt(token);
        assertNull(jwt.expired());
        assertNull(jwt.expiresAt());
    }

    @Test
    void timestampAcceptsMillisecondsAndDateOnly() {
        assertEquals(1_700_000_000L, tools.timestamp("1700000000000").unixSeconds());
        assertEquals("2024-01-01T00:00:00.000Z", tools.timestamp("2024-01-01").iso());
    }

    private static String b64(String s) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
}
