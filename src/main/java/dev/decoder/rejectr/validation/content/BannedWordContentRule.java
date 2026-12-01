package dev.decoder.rejectr.validation.content;

import dev.decoder.rejectr.validation.ContentRule;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

@Component
@Order(2)
public class BannedWordContentRule implements ContentRule {

    private final List<Pattern> patterns;

    public BannedWordContentRule() {
        this.patterns = loadPatterns();
    }

    @Override
    public Optional<String> violation(String text) {
        for (Pattern pattern : patterns) {
            if (pattern.matcher(text).find()) {
                return Optional.of("story contains language that is not allowed");
            }
        }
        return Optional.empty();
    }

    private static List<Pattern> loadPatterns() {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ClassPathResource("banned-words.txt").getInputStream(), StandardCharsets.UTF_8))) {
            return reader.lines()
                    .map(String::trim)
                    .filter(line -> !line.isEmpty() && !line.startsWith("#"))
                    .map(word -> Pattern.compile("\\b" + Pattern.quote(word) + "\\b", Pattern.CASE_INSENSITIVE))
                    .toList();
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to load banned-words.txt", ex);
        }
    }
}
