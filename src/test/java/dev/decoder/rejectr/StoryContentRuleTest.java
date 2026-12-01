package dev.decoder.rejectr;

import dev.decoder.rejectr.validation.ContentRule;
import dev.decoder.rejectr.validation.StoryContentValidator;
import dev.decoder.rejectr.validation.content.BannedWordContentRule;
import dev.decoder.rejectr.validation.content.LinkContentRule;
import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StoryContentRuleTest {

    private final StoryContentValidator validator = new StoryContentValidator(
            List.of(new LinkContentRule(), new BannedWordContentRule()));

    @Test
    void rejectsHttpLink() {
        assertFalse(validator.isValid("Check this https://example.com now", ctx()));
    }

    @Test
    void rejectsWwwLink() {
        assertFalse(validator.isValid("see www.example.com for details", ctx()));
    }

    @Test
    void rejectsBareDomain() {
        assertFalse(validator.isValid("message me on example.com please", ctx()));
    }

    @Test
    void allowsNormalText() {
        assertTrue(validator.isValid("I went through five rounds and then got silence.", null));
    }

    @Test
    void rejectsBannedWordCaseInsensitive() {
        assertFalse(validator.isValid("they called me an ASSHOLE in the email", ctx()));
    }

    @Test
    void allowsWordContainingBannedSubstring() {
        assertTrue(validator.isValid("classic interview process", null)); // "ass" is in list but word boundary prevents matching inside "classic"
    }

    @Test
    void addingNewRuleNeedsNoExistingRuleChange() {
        ContentRule newRule = text -> text.contains("forbidden")
                ? Optional.of("custom rule rejected")
                : Optional.empty();
        StoryContentValidator extended = new StoryContentValidator(
                List.of(new LinkContentRule(), new BannedWordContentRule(), newRule));

        assertTrue(extended.isValid("clean story", null));
        assertFalse(extended.isValid("this is forbidden", ctx()));
    }

    private static ConstraintValidatorContext ctx() {
        ConstraintValidatorContext ctx = mock(ConstraintValidatorContext.class);
        ConstraintValidatorContext.ConstraintViolationBuilder builder =
                mock(ConstraintValidatorContext.ConstraintViolationBuilder.class);
        when(ctx.buildConstraintViolationWithTemplate(anyString())).thenReturn(builder);
        when(builder.addConstraintViolation()).thenReturn(ctx);
        return ctx;
    }
}
