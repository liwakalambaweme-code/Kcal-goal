package com.kcalgoal.social;

import java.security.interfaces.RSAPublicKey;

/** Where the provider's public signing keys come from. A test can replace it with fixed keys. */
public interface JwksSource {

    /** The public key with this id, or null when the provider has no such key. */
    RSAPublicKey key(Provider provider, String keyId);
}
