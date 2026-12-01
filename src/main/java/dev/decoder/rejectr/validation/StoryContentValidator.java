package dev.decoder.rejectr.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class StoryContentValidator implements ConstraintValidator<StoryContent, String> {

    private final List<ContentRule> rules;

    public StoryContentValidator() {
        this(loadFallback());
    }

    @Autowired
    public StoryContentValidator(List<ContentRule> rules) {
        this.rules = (rules == null || rules.isEmpty()) ? loadFallback() : rules;
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true;
        }
        for (ContentRule rule : rules) {
            Optional<String> violation = rule.violation(value);
            if (violation.isPresent()) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate(violation.get()).addConstraintViolation();
                return false;
            }
        }
        return true;
    }

    private static List<ContentRule> loadFallback() {
        try {
            return List.of(
                    (ContentRule) Class.forName("dev.decoder.rejectr.validation.content.LinkContentRule")
                            .getDeclaredConstructor().newInstance(),
                    (ContentRule) Class.forName("dev.decoder.rejectr.validation.content.BannedWordContentRule")
                            .getDeclaredConstructor().newInstance());
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot load content rules", ex);
        }
    }
}
