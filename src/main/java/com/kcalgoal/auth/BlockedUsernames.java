package com.kcalgoal.auth;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Decides whether a username is reserved or offensive.
 * Words come from classpath:blocked-usernames.txt plus an optional external file
 * (property kcalgoal.blocked-usernames-file) so the list can grow without code changes.
 * Matching is by whole word (no substring matching), after lowercasing and undoing
 * simple look-alike tricks (0 -> o, 1 -> i, 3 -> e, 4 -> a, 5 -> s, 7 -> t, $ -> s).
 */
@Component
public class BlockedUsernames {

    private final Set<String> blocked = new HashSet<>();

    public BlockedUsernames(@Value("${kcalgoal.blocked-usernames-file:}") String externalFile) {
        try {
            var resource = new ClassPathResource("blocked-usernames.txt");
            if (resource.exists()) {
                try (var in = resource.getInputStream()) {
                    load(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                }
            }
            if (externalFile != null && !externalFile.isBlank()) {
                load(Files.readString(Path.of(externalFile)));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the blocked usernames list", e);
        }
    }

    private void load(String text) {
        for (String line : text.split("\\R")) {
            String word = line.strip().toLowerCase(Locale.ROOT);
            if (!word.isEmpty() && !word.startsWith("#")) {
                blocked.add(word);
            }
        }
    }

    public boolean isBlocked(String username) {
        String raw = username.toLowerCase(Locale.ROOT);
        String joined = leet(raw.replaceAll("[._\\-\\s]", ""));
        if (blocked.contains(joined)) {
            return true;
        }
        for (String token : raw.split("[^\\p{L}]+")) {
            if (blocked.contains(token)) {
                return true;
            }
        }
        for (String token : leet(raw).split("[^\\p{L}]+")) {
            if (blocked.contains(token)) {
                return true;
            }
        }
        return false;
    }

    private static String leet(String s) {
        return s.replace('0', 'o').replace('1', 'i').replace('3', 'e')
                .replace('4', 'a').replace('5', 's').replace('7', 't').replace('$', 's');
    }
}