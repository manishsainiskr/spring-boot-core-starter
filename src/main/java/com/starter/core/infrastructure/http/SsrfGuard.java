package com.starter.core.infrastructure.http;

import com.starter.core.common.exception.BadRequestException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Validates outbound HTTP URLs to prevent Server-Side Request Forgery (SSRF) against internal,
 * loopback, link-local, or cloud metadata addresses.
 */
@Component
public class SsrfGuard {

    private static final Set<String> ALLOWED_SCHEMES = Set.of("http", "https");

    public URI validateOutboundUri(String rawUrl) {
        if (!StringUtils.hasText(rawUrl)) {
            throw new BadRequestException("Outbound URL must not be blank.");
        }
        URI uri;
        try {
            uri = URI.create(rawUrl.trim());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Malformed outbound URL.");
        }

        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_SCHEMES.contains(scheme)) {
            throw new BadRequestException("Unsupported URL scheme: " + scheme);
        }

        String host = uri.getHost();
        if (!StringUtils.hasText(host)) {
            throw new BadRequestException("Outbound URL must include a valid host.");
        }

        try {
            InetAddress[] addresses = InetAddress.getAllByName(host);
            for (InetAddress addr : addresses) {
                if (isBlockedAddress(addr)) {
                    throw new BadRequestException(
                            "Outbound request to private or internal network address is blocked.");
                }
            }
        } catch (UnknownHostException ex) {
            throw new BadRequestException("Unable to resolve outbound host: " + host);
        }

        return uri;
    }

    public boolean isBlockedAddress(InetAddress address) {
        return address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()
                || isCarrierGradeNat(address);
    }

    private boolean isCarrierGradeNat(InetAddress address) {
        byte[] bytes = address.getAddress();
        if (bytes.length != 4) {
            return false;
        }
        int first = bytes[0] & 0xFF;
        int second = bytes[1] & 0xFF;
        // 100.64.0.0/10
        return first == 100 && second >= 64 && second <= 127;
    }
}
