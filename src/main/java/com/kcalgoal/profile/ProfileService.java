package com.kcalgoal.profile;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.session.SessionUser;
import com.kcalgoal.weight.WeightEntry;
import com.kcalgoal.weight.WeightService;
import com.kcalgoal.weight.WeightSource;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final UserProfileRepository profiles;
    private final AgeGate ageGate;
    private final WeightService weights;
    private final UserClock clock;

    public ProfileService(UserProfileRepository profiles, AgeGate ageGate,
                          WeightService weights, UserClock clock) {
        this.profiles = profiles;
        this.ageGate = ageGate;
        this.weights = weights;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public ProfileDtos.ProfileResponse get(SessionUser user) {
        UserProfile p = profiles.findById(user.userId()).orElse(new UserProfile(user.userId()));
        return toResponse(user, p);
    }

    @Transactional
    public ProfileDtos.ProfileResponse update(SessionUser user, ProfileDtos.UpdateProfileRequest req) {
        UUID userId = user.userId();
        boolean confirm = Boolean.TRUE.equals(req.confirmUnusual());
        UserProfile p = profiles.findById(userId).orElseGet(() -> new UserProfile(userId));
        LocalDate today = clock.today(userId);

        // ---- age policy first: an under-13 answer blocks the account ----
        LocalDate dob = null;
        boolean estimate = false;
        if (req.dateOfBirth() != null) {
            dob = req.dateOfBirth();
            if (dob.isAfter(today)) {
                throw ApiException.invalidField("dateOfBirth", "Date of birth cannot be in the future.");
            }
            estimate = false;
        } else if (req.age() != null) {
            dob = today.minusYears(req.age());
            estimate = true;
        }
        if (dob != null) {
            int age = AgePolicy.ageOn(dob, today);
            if (age > AgePolicy.MAXIMUM_AGE) {
                throw ApiException.invalidField("dateOfBirth", "Please check the date of birth.");
            }
            if (AgePolicy.bandFor(age) == AgeBand.UNDER_13) {
                ageGate.blockUnderAge(userId);
                throw ApiException.forbidden("UNDER_MINIMUM_AGE",
                        "You need to be at least 13 to use this app. Your account has been closed.");
            }
            p.setDateOfBirth(dob, estimate);
        }

        if (req.sex() != null) p.setSex(req.sex());
        if (req.activityLevel() != null) p.setActivityLevel(req.activityLevel());
        if (req.trainingLevel() != null) p.setTrainingLevel(req.trainingLevel());
        if (req.heightUnit() != null) p.setHeightUnit(req.heightUnit());
        if (req.weightUnit() != null) p.setWeightUnit(req.weightUnit());
        if (req.onboardingStatus() != null) p.setOnboardingStatus(req.onboardingStatus());
        if (req.timeZone() != null) {
            try {
                ZoneId.of(req.timeZone());
            } catch (DateTimeException e) {
                throw ApiException.invalidField("timeZone", "That time zone is not recognised.");
            }
            p.setTimeZone(req.timeZone());
        }

        if (req.height() != null) {
            BigDecimal cm = req.height().toCm();
            if (cm == null) {
                throw ApiException.invalidField("height", "Enter a height and its unit.");
            }
            String impossible = BodyChecks.impossibleHeight(cm);
            if (impossible != null) {
                throw ApiException.invalidField("height", impossible);
            }
            String warning = confirm ? null : BodyChecks.unusualHeight(cm);
            if (warning != null) {
                throw ApiException.confirmationRequired("height", warning);
            }
            p.setHeightCm(cm);
        }
        // the new height must be saved before the weight check, which looks at both
        UserProfile saved = profiles.saveAndFlush(p);
        if (req.weight() != null) {
            weights.record(userId, req.weight().toKg(), null, null, WeightSource.PROFILE, confirm);
        }
        return toResponse(user, saved);
    }

    private ProfileDtos.ProfileResponse toResponse(SessionUser user, UserProfile p) {
        LocalDate today = clock.today(user.userId());
        Integer age = p.getDateOfBirth() == null ? null : AgePolicy.ageOn(p.getDateOfBirth(), today);
        AgeBand band = age == null ? null : AgePolicy.bandFor(age);
        ProfileDtos.HeightView height = null;
        if (p.getHeightCm() != null) {
            var fi = Measurements.cmToFeetInches(p.getHeightCm());
            height = new ProfileDtos.HeightView(p.getHeightCm(), Measurements.cmToInches(p.getHeightCm()), fi.feet(), fi.inches());
        }
        Optional<WeightEntry> latest = weights.latest(user.userId());
        ProfileDtos.WeightView weight = latest.map(w -> new ProfileDtos.WeightView(
                w.getWeightKg(), Measurements.kgToLb(w.getWeightKg()), w.getEntryDate())).orElse(null);
        List<String> missing = new ArrayList<>();
        if (p.getDateOfBirth() == null) missing.add("dateOfBirth");
        if (p.getSex() == null) missing.add("sex");
        if (p.getHeightCm() == null) missing.add("height");
        if (weight == null) missing.add("weight");
        if (p.getActivityLevel() == null) missing.add("activityLevel");
        return new ProfileDtos.ProfileResponse(user.username(), user.email(), user.emailVerified(),
                p.getDateOfBirth(), age, band, p.isDobIsEstimate(), p.getSex(), height, weight,
                p.getActivityLevel(), p.getTrainingLevel(), p.getHeightUnit(), p.getWeightUnit(), p.getTimeZone(),
                p.getOnboardingStatus(), missing, missing.isEmpty());
    }
}