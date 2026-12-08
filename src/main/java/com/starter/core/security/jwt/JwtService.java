package com.starter.core.security.jwt;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.JWSVerifier;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.starter.core.common.exception.UnauthorizedException;
import com.starter.core.config.SecurityProperties;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.text.ParseException;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class JwtService {

    private final SecurityProperties securityProperties;
    private final JWSAlgorithm algorithm;
    private final JWSSigner signer;
    private final JWSVerifier verifier;

    public JwtService(SecurityProperties securityProperties) {
        this.securityProperties = securityProperties;
        SecurityProperties.Jwt jwt = securityProperties.getJwt();

        if (StringUtils.hasText(jwt.getRsaPrivateKeyPem())
                && StringUtils.hasText(jwt.getRsaPublicKeyPem())) {
            try {
                RSAPrivateKey privateKey = parseRsaPrivateKey(jwt.getRsaPrivateKeyPem());
                RSAPublicKey publicKey = parseRsaPublicKey(jwt.getRsaPublicKeyPem());
                this.algorithm = JWSAlgorithm.RS256;
                this.signer = new RSASSASigner(privateKey);
                this.verifier = new RSASSAVerifier(publicKey);
            } catch (Exception ex) {
                throw new IllegalStateException("Failed to initialize RSA JWT keys", ex);
            }
        } else {
            byte[] secret = jwt.getHmacSecret().getBytes(StandardCharsets.UTF_8);
            if (secret.length < 32) {
                throw new IllegalStateException(
                        "app.security.jwt.hmac-secret must be at least 32 bytes");
            }
            try {
                this.algorithm = JWSAlgorithm.HS512;
                this.signer = new MACSigner(secret);
                this.verifier = new MACVerifier(secret);
            } catch (JOSEException ex) {
                throw new IllegalStateException("Failed to initialize HMAC JWT signer", ex);
            }
        }
    }

    public String generateAccessToken(String userId, String sessionId) {
        Instant now = Instant.now();
        Instant expiresAt =
                now.plusSeconds(securityProperties.getJwt().getAccessExpirationSeconds());

        JWTClaimsSet claims =
                new JWTClaimsSet.Builder()
                        .subject(userId)
                        .issuer(securityProperties.getJwt().getIssuer())
                        .audience(securityProperties.getJwt().getAudience())
                        .issueTime(Date.from(now))
                        .notBeforeTime(Date.from(now))
                        .expirationTime(Date.from(expiresAt))
                        .jwtID(UUID.randomUUID().toString())
                        .claim("sid", sessionId)
                        .build();

        JWSHeader header =
                new JWSHeader.Builder(algorithm)
                        .keyID(securityProperties.getJwt().getKeyId())
                        .build();

        SignedJWT signedJWT = new SignedJWT(header, claims);
        try {
            signedJWT.sign(signer);
            return signedJWT.serialize();
        } catch (JOSEException ex) {
            throw new IllegalStateException("Failed to sign JWT access token", ex);
        }
    }

    public DecodedJwt validateAndDecode(String token) {
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            if (!algorithm.equals(jwt.getHeader().getAlgorithm())) {
                throw new UnauthorizedException("Invalid JWT signing algorithm");
            }
            if (!jwt.verify(verifier)) {
                throw new UnauthorizedException("Invalid JWT signature");
            }

            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Instant now = Instant.now();

            if (!securityProperties.getJwt().getIssuer().equals(claims.getIssuer())) {
                throw new UnauthorizedException("Invalid JWT issuer");
            }
            if (claims.getAudience() == null
                    || !claims.getAudience().contains(securityProperties.getJwt().getAudience())) {
                throw new UnauthorizedException("Invalid JWT audience");
            }
            if (claims.getExpirationTime() == null
                    || claims.getExpirationTime().toInstant().isBefore(now)) {
                throw new UnauthorizedException("Access token has expired");
            }
            if (claims.getNotBeforeTime() != null
                    && claims.getNotBeforeTime().toInstant().isAfter(now.plusSeconds(5))) {
                throw new UnauthorizedException("Access token is not active yet");
            }

            String subject = claims.getSubject();
            String sessionId = claims.getStringClaim("sid");
            Instant issuedAt =
                    claims.getIssueTime() != null ? claims.getIssueTime().toInstant() : now;

            if (!StringUtils.hasText(subject) || !StringUtils.hasText(sessionId)) {
                throw new UnauthorizedException("Access token missing required claims");
            }

            return new DecodedJwt(subject, sessionId, claims.getJWTID(), issuedAt);
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (ParseException | JOSEException ex) {
            throw new UnauthorizedException("Malformed or invalid access token");
        }
    }

    private static RSAPrivateKey parseRsaPrivateKey(String pem) throws Exception {
        String clean =
                pem.replace("-----BEGIN PRIVATE KEY-----", "")
                        .replace("-----END PRIVATE KEY-----", "")
                        .replaceAll("\\s", "");
        byte[] decoded = Base64.getDecoder().decode(clean);
        return (RSAPrivateKey)
                KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(decoded));
    }

    private static RSAPublicKey parseRsaPublicKey(String pem) throws Exception {
        String clean =
                pem.replace("-----BEGIN PUBLIC KEY-----", "")
                        .replace("-----END PUBLIC KEY-----", "")
                        .replaceAll("\\s", "");
        byte[] decoded = Base64.getDecoder().decode(clean);
        return (RSAPublicKey)
                KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(decoded));
    }

    public record DecodedJwt(String userId, String sessionId, String tokenId, Instant issuedAt) {}
}
