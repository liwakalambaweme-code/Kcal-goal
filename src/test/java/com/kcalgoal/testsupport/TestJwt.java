package com.kcalgoal.testsupport;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.util.Base64;

/** Builds signed ID tokens for tests (the same shape Google and Apple produce). */
public final class TestJwt {

    private TestJwt() {}

    public static KeyPair newKeyPair() {
        try {
            KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
            gen.initialize(2048);
            return gen.generateKeyPair();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String b64(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** Signs header.claims with the private key using RS256, writing alg into the header as given. */
    public static String sign(KeyPair keys, String kid, String alg, String claimsJson) {
        try {
            String header = b64(("{\"alg\":\"" + alg + "\",\"kid\":\"" + kid + "\"}").getBytes(StandardCharsets.UTF_8));
            String payload = b64(claimsJson.getBytes(StandardCharsets.UTF_8));
            Signature sig = Signature.getInstance("SHA256withRSA");
            sig.initSign(keys.getPrivate());
            sig.update((header + "." + payload).getBytes(StandardCharsets.US_ASCII));
            return header + "." + payload + "." + b64(sig.sign());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public static String sign(KeyPair keys, String kid, String claimsJson) {
        return sign(keys, kid, "RS256", claimsJson);
    }

    /** aud is written as a JSON string; emailVerified as a boolean. */
    public static String claims(String iss, String aud, long expEpochSeconds, String sub, String email, boolean emailVerified) {
        return "{\"iss\":\"" + iss + "\",\"aud\":\"" + aud + "\",\"exp\":" + expEpochSeconds + ",\"sub\":\"" + sub
                + "\",\"email\":\"" + email + "\",\"email_verified\":" + emailVerified + "}";
    }
}
