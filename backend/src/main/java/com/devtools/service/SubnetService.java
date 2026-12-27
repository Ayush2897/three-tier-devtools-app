package com.devtools.service;

import com.devtools.exception.ToolException;
import com.devtools.model.Dtos.SubnetInfo;
import com.devtools.model.Dtos.SubnetResult;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class SubnetService {
    private static final int MAX_SUBNETS = 256;

    public SubnetResult calculate(String cidr, Integer newPrefix) {
        String[] parts = cidr.trim().split("/", -1);
        if (parts.length != 2 || !parts[1].matches("\\d{1,2}") || Integer.parseInt(parts[1]) > 32) {
            throw new ToolException("CIDR must look like 192.168.1.10/24");
        }
        long addr = ipToLong(parts[0]);
        int prefix = Integer.parseInt(parts[1]);
        SubnetInfo info = describe(addr, prefix);

        List<SubnetInfo> subnets = null;
        if (newPrefix != null) {
            if (newPrefix <= prefix || newPrefix > 32) {
                throw new ToolException("\"newPrefix\" must be an integer between " + (prefix + 1) + " and 32");
            }
            long count = 1L << (newPrefix - prefix);
            if (count > MAX_SUBNETS) {
                throw new ToolException("Splitting would produce more than 256 subnets; choose a smaller newPrefix");
            }
            long size = 1L << (32 - newPrefix);
            long base = addr & mask(prefix);
            subnets = IntStream.range(0, (int) count)
                    .mapToObj(i -> describe(base + i * size, newPrefix))
                    .collect(Collectors.toList());
        }

        String binaryMask = toBinary(mask(prefix));
        return new SubnetResult(
                info.cidr(), info.network(), info.broadcast(), info.netmask(), info.wildcard(),
                info.firstHost(), info.lastHost(), info.totalAddresses(), info.usableHosts(),
                longToIp(addr), prefix, ipClass((int) (addr >> 24)), isPrivate(addr), binaryMask, subnets);
    }

    private static SubnetInfo describe(long addr, int prefix) {
        long mask = mask(prefix);
        long network = addr & mask;
        long broadcast = network | (~mask & 0xFFFFFFFFL);
        long total = 1L << (32 - prefix);
        long first, last, usable;
        if (prefix == 32) {
            first = last = network;
            usable = 1;
        } else if (prefix == 31) {
            first = network;
            last = broadcast;
            usable = 2;
        } else {
            first = network + 1;
            last = broadcast - 1;
            usable = total - 2;
        }
        return new SubnetInfo(
                longToIp(network) + "/" + prefix, longToIp(network), longToIp(broadcast), longToIp(mask),
                longToIp(~mask & 0xFFFFFFFFL), longToIp(first), longToIp(last), total, usable);
    }

    private static long mask(int prefix) {
        return prefix == 0 ? 0 : (0xFFFFFFFFL << (32 - prefix)) & 0xFFFFFFFFL;
    }

    private static long ipToLong(String ip) {
        String[] octets = ip.split("\\.", -1);
        if (octets.length != 4) throw new ToolException("Invalid IPv4 address: " + ip);
        long n = 0;
        for (String o : octets) {
            if (!o.matches("\\d{1,3}") || Integer.parseInt(o) > 255) throw new ToolException("Invalid IPv4 address: " + ip);
            n = n * 256 + Integer.parseInt(o);
        }
        return n;
    }

    private static String longToIp(long n) {
        return ((n >> 24) & 255) + "." + ((n >> 16) & 255) + "." + ((n >> 8) & 255) + "." + (n & 255);
    }

    private static String toBinary(long n) {
        return IntStream.of(24, 16, 8, 0)
                .mapToObj(shift -> String.format("%8s", Long.toBinaryString((n >> shift) & 255)).replace(' ', '0'))
                .collect(Collectors.joining("."));
    }

    private static String ipClass(int firstOctet) {
        if (firstOctet < 128) return "A";
        if (firstOctet < 192) return "B";
        if (firstOctet < 224) return "C";
        if (firstOctet < 240) return "D (multicast)";
        return "E (reserved)";
    }

    private static boolean isPrivate(long addr) {
        return (addr >> 24) == 10 || (addr >> 20) == ((172 << 4) | 1) || (addr >> 16) == ((192 << 8) | 168);
    }
}
