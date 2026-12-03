package com.kcalgoal.diary;

import com.kcalgoal.common.ApiException;
import com.kcalgoal.profile.UserClock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WaterService {

    private static final int ASK_ABOVE_ML = 1500;
    private static final int MAX_ML = 3000;
    private static final LocalDate EARLIEST = LocalDate.of(2020, 1, 1);

    private final WaterEntryRepository water;
    private final UserClock clock;

    public WaterService(WaterEntryRepository water, UserClock clock) {
        this.water = water;
        this.clock = clock;
    }

    @Transactional
    public DiaryDtos.WaterView add(UUID userId, int ml, LocalDate date, boolean confirm) {
        LocalDate today = clock.today(userId);
        LocalDate day = date == null ? today : date;
        if (day.isAfter(today)) {
            throw ApiException.invalidField("date", "The date cannot be in the future.");
        }
        if (day.isBefore(EARLIEST)) {
            throw ApiException.invalidField("date", "That date is too far in the past.");
        }
        if (ml < 10 || ml > MAX_ML) {
            throw ApiException.invalidField("ml", "Enter between 10 and " + MAX_ML + " ml.");
        }
        if (!confirm && ml > ASK_ABOVE_ML) {
            throw ApiException.confirmationRequired("ml", ml + " ml in one go is a lot. Are you sure?");
        }
        return view(water.save(new WaterEntry(userId, day, ml)));
    }

    @Transactional(readOnly = true)
    public DiaryDtos.WaterDay day(UUID userId, LocalDate date) {
        LocalDate day = date == null ? clock.today(userId) : date;
        List<WaterEntry> list = water.forDay(userId, day);
        return new DiaryDtos.WaterDay(day, list.stream().mapToInt(WaterEntry::getMl).sum(),
                list.stream().map(WaterService::view).toList());
    }

    @Transactional
    public void delete(UUID userId, UUID id) {
        WaterEntry w = water.findOwned(id, userId)
                .orElseThrow(() -> ApiException.notFound("ENTRY_NOT_FOUND", "That water entry was not found."));
        water.delete(w);
    }

    private static DiaryDtos.WaterView view(WaterEntry w) {
        return new DiaryDtos.WaterView(w.getId().toString(), w.getEntryDate(), w.getMl(), w.getCreatedAt());
    }
}