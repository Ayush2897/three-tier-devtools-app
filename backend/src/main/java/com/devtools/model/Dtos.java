package com.devtools.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;

public final class Dtos {
    private Dtos() {}

    public record TextRequest(@NotBlank String input, String mode, Boolean urlSafe) {}

    public record JsonRequest(@NotBlank String input, Integer indent, Boolean minify, Boolean sortKeys) {}

    public record HashRequest(@NotBlank String input, String algorithm) {}

    public record SubnetRequest(@NotBlank String cidr, Integer newPrefix) {}

    public record JwtRequest(@NotBlank String token) {}

    public record UuidRequest(Integer count) {}

    public record TimestampRequest(String value) {}

    public record TextResponse(String output) {}

    public record SubnetInfo(
            String cidr, String network, String broadcast, String netmask, String wildcard,
            String firstHost, String lastHost, long totalAddresses, long usableHosts) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record SubnetResult(
            String cidr, String network, String broadcast, String netmask, String wildcard,
            String firstHost, String lastHost, long totalAddresses, long usableHosts,
            String inputAddress, int prefix, String ipClass, boolean privateAddress, String binaryMask,
            List<SubnetInfo> subnets) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record JwtResult(
            Map<String, Object> header, Map<String, Object> payload, String signature,
            String expiresAt, Boolean expired) {}

    public record TimestampResult(String iso, String utc, long unixSeconds, long unixMilliseconds) {}
}
