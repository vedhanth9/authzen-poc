package com.authzen.shared.trat;

import com.authzen.shared.dto.TratDto;
import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.*;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jwt.*;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class TratService {

    private static final Logger log = LoggerFactory.getLogger(TratService.class);
    private static final long TTL_SECONDS = 90;

    private RSAPrivateKey privateKey;
    private RSAPublicKey publicKey;
    private boolean signingEnabled = false;

    @PostConstruct
    public void generateKeyPair() {
        try {
            KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
            kpg.initialize(2048);
            KeyPair keyPair = kpg.generateKeyPair();
            this.privateKey = (RSAPrivateKey) keyPair.getPrivate();
            this.publicKey = (RSAPublicKey) keyPair.getPublic();
            this.signingEnabled = true;
            log.info("TratService: RSA 2048-bit key pair generated");
        } catch (Exception e) {
            log.warn("TratService: key pair generation skipped (downstream mode)");
        }
    }

    /** Called by downstream services to load only the public key from JWKS JSON */
    public void loadPublicKeyFromJwks(String jwksJson) {
        try {
            JWKSet jwkSet = JWKSet.parse(jwksJson);
            RSAKey rsaKey = (RSAKey) jwkSet.getKeys().get(0);
            this.publicKey = rsaKey.toRSAPublicKey();
            this.signingEnabled = false;
            log.info("TratService: public key loaded from JWKS");
        } catch (Exception e) {
            throw new RuntimeException("Failed to load public key from JWKS", e);
        }
    }

    public TratDto mintTrat(String userId, String resource, String action, String pdpDecisionId) {
        if (!signingEnabled || privateKey == null) {
            throw new IllegalStateException("TratService is not configured for signing (no private key)");
        }
        try {
            String txnId = UUID.randomUUID().toString();
            Instant now = Instant.now();
            Instant exp = now.plusSeconds(TTL_SECONDS);

            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .issuer("api-gateway")
                    .subject(userId)
                    .issueTime(Date.from(now))
                    .expirationTime(Date.from(exp))
                    .jwtID(UUID.randomUUID().toString())
                    .claim("txn", txnId)
                    .claim("azp", "downstream-service")
                    .claim("original_resource", resource)
                    .claim("original_action", action)
                    .claim("scope", resource + ":" + action)
                    .claim("pdp_decision_id", pdpDecisionId)
                    .build();

            JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.RS256).type(JOSEObjectType.JWT).build();
            SignedJWT jwt = new SignedJWT(header, claims);
            jwt.sign(new RSASSASigner(privateKey));

            return new TratDto(jwt.serialize(), txnId, exp.toEpochMilli());
        } catch (Exception e) {
            throw new RuntimeException("Failed to mint TraT", e);
        }
    }

    public TratClaims validateTrat(String token) {
        if (publicKey == null) {
            throw new IllegalStateException("TratService has no public key for validation");
        }
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            RSASSAVerifier verifier = new RSASSAVerifier(publicKey);
            if (!jwt.verify(verifier)) {
                throw new TratValidationException("Signature verification failed");
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            if (new Date().after(claims.getExpirationTime())) {
                throw new TratExpiredException("TraT has expired");
            }
            TratClaims result = new TratClaims();
            result.setSubject(claims.getSubject());
            result.setTransactionId((String) claims.getClaim("txn"));
            result.setOriginalResource((String) claims.getClaim("original_resource"));
            result.setOriginalAction((String) claims.getClaim("original_action"));
            result.setScope((String) claims.getClaim("scope"));
            result.setPdpDecisionId((String) claims.getClaim("pdp_decision_id"));
            result.setExpiresAt(claims.getExpirationTime().getTime());
            return result;
        } catch (TratValidationException | TratExpiredException e) {
            throw e;
        } catch (Exception e) {
            throw new TratValidationException("Invalid TraT: " + e.getMessage());
        }
    }

    /** Returns JWKS JSON containing the public key */
    public String getJwksJson() {
        if (publicKey == null) {
            throw new IllegalStateException("No public key available");
        }
        try {
            RSAKey rsaKey = new RSAKey.Builder(publicKey)
                    .keyUse(KeyUse.SIGNATURE)
                    .algorithm(JWSAlgorithm.RS256)
                    .keyID("trat-key-1")
                    .build();
            return new JWKSet(rsaKey).toPublicJWKSet().toString();
        } catch (Exception e) {
            throw new RuntimeException("Failed to build JWKS", e);
        }
    }

    public RSAPublicKey getPublicKey() {
        return publicKey;
    }

    public boolean isSigningEnabled() {
        return signingEnabled;
    }
}
