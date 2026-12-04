package com.kcalgoal.social;

import com.kcalgoal.account.AccountStatusRules;
import com.kcalgoal.auth.BlockedUsernames;
import com.kcalgoal.auth.LoginDtos.LoginResponse;
import com.kcalgoal.auth.TermsProperties;
import com.kcalgoal.common.ApiException;
import com.kcalgoal.session.SessionService;
import com.kcalgoal.user.User;
import com.kcalgoal.user.UserRepository;
import com.kcalgoal.user.UserStatus;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sign in with Google or Apple. A known identity logs straight in. An unknown identity whose (provider-verified)
 * email matches an existing account is linked to it. Otherwise a new account is created, which needs the terms
 * to be accepted. New accounts get a random password nobody knows (they sign in through the provider, or use
 * "forgot password" to choose one).
 */
@Service
public class SocialLoginService {

    private final IdTokenVerifier verifier;
    private final AuthIdentityRepository identities;
    private final UserRepository users;
    private final SessionService sessions;
    private final PasswordEncoder encoder;
    private final TermsProperties terms;
    private final BlockedUsernames blocked;
    private final SecureRandom random = new SecureRandom();

    public SocialLoginService(IdTokenVerifier verifier, AuthIdentityRepository identities, UserRepository users,
                              SessionService sessions, PasswordEncoder encoder, TermsProperties terms,
                              BlockedUsernames blocked) {
        this.verifier = verifier;
        this.identities = identities;
        this.users = users;
        this.sessions = sessions;
        this.encoder = encoder;
        this.terms = terms;
        this.blocked = blocked;
    }

    @Transactional
    public LoginResponse login(SocialDtos.SocialLoginRequest req) {
        Instant now = Instant.now();
        IdTokenVerifier.ExternalIdentity who = verifier.verify(req.provider(), req.idToken().trim(), now);

        Optional<AuthIdentity> known = identities.findIdentity(who.provider(), who.subject());
        User user;
        if (known.isPresent()) {
            user = users.findById(known.get().getUserId())
                    .orElseThrow(() -> ApiException.unauthorized("INVALID_ID_TOKEN", "That sign-in could not be verified."));
        } else {
            if (who.email() == null || !who.emailVerified()) {
                throw ApiException.badRequest("EMAIL_NOT_VERIFIED_BY_PROVIDER",
                        "The provider did not confirm an email address for this sign-in.");
            }
            Optional<User> sameEmail = users.findByEmail(who.email());
            if (sameEmail.isPresent()) {
                user = sameEmail.get();
                if (user.getEmailVerifiedAt() == null) {
                    user.setEmailVerifiedAt(now);   // the provider has confirmed this email
                }
            } else {
                if (!Boolean.TRUE.equals(req.termsAccepted())) {
                    throw ApiException.fieldError(org.springframework.http.HttpStatus.CONFLICT, "TERMS_REQUIRED",
                            "termsAccepted", "Please accept the terms to create your account.");
                }
                user = createAccount(who, now);
            }
            identities.save(new AuthIdentity(user.getId(), who.provider(), who.subject(), who.email()));
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            if (!AccountStatusRules.canRestore(user, now)) {
                throw ApiException.unauthorized("INVALID_ID_TOKEN", "That sign-in could not be verified.");
            }
            AccountStatusRules.restore(user);
        }
        String token = sessions.create(user);
        return new LoginResponse(token, user.getId(), user.getUsername(), user.getEmail(), user.isEmailVerified());
    }

    private User createAccount(IdTokenVerifier.ExternalIdentity who, Instant now) {
        byte[] secret = new byte[32];
        random.nextBytes(secret);
        String hash = encoder.encode(Base64.getUrlEncoder().withoutPadding().encodeToString(secret));
        User user = new User(freeUsername(who.email()), who.email(), hash, terms.currentVersion(), now);
        user.setEmailVerifiedAt(now);
        return users.saveAndFlush(user);
    }

    /** A readable username from the email, made unique with a few digits. */
    private String freeUsername(String email) {
        String base = email.substring(0, email.indexOf('@')).toLowerCase().replaceAll("[^a-z0-9]", "");
        if (base.isEmpty()) {
            base = "user";
        }
        if (base.length() > 20) {
            base = base.substring(0, 20);
        }
        for (int i = 0; i < 30; i++) {
            String candidate = base + (1000 + random.nextInt(9000));
            if (!blocked.isBlocked(candidate) && users.findByUsername(candidate).isEmpty()) {
                return candidate;
            }
        }
        return "user" + Long.toString(random.nextLong() & Long.MAX_VALUE, 36);
    }
}
