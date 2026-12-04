package com.kcalgoal.support;

import com.kcalgoal.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupportService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final SupportInfoRepository repo;
    private final String adminKey;

    public SupportService(SupportInfoRepository repo, @Value("${kcalgoal.admin.api-key:}") String adminKey) {
        this.repo = repo;
        this.adminKey = adminKey == null ? "" : adminKey;
    }

    @Transactional(readOnly = true)
    public SupportDtos.View get() {
        return SupportDtos.View.of(current());
    }

    /** Changing the support details needs the admin key (header X-Admin-Key). No key configured = disabled. */
    @Transactional
    public SupportDtos.View update(String providedKey, SupportDtos.UpdateRequest r) {
        if (adminKey.isBlank()) {
            throw ApiException.forbidden("ADMIN_DISABLED", "Changing support details is not enabled.");
        }
        boolean ok = providedKey != null && MessageDigest.isEqual(
                providedKey.getBytes(StandardCharsets.UTF_8), adminKey.getBytes(StandardCharsets.UTF_8));
        if (!ok) {
            throw ApiException.forbidden("ADMIN_KEY_INVALID", "The admin key is missing or wrong.");
        }
        SupportInfo s = current();
        if (r.email() != null) {
            String email = r.email().trim();
            if (!EMAIL.matcher(email).matches()) {
                throw ApiException.invalidField("email", "Enter a valid email address.");
            }
            s.setEmail(email);
        }
        if (r.phone() != null) s.setPhone(blankToNull(r.phone()));
        if (r.hours() != null) s.setHours(blankToNull(r.hours()));
        if (r.website() != null) s.setWebsite(blankToNull(r.website()));
        return SupportDtos.View.of(repo.save(s));
    }

    private SupportInfo current() {
        return repo.findById(SupportInfo.ROW_ID)
                .orElseThrow(() -> ApiException.notFound("SUPPORT_INFO_MISSING", "Support details are not set up yet."));
    }

    private static String blankToNull(String s) {
        return s.isBlank() ? null : s.trim();
    }
}
