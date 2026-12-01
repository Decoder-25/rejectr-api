package dev.decoder.rejectr.validation.content;

import dev.decoder.rejectr.validation.ContentRule;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.regex.Pattern;

@Component
@Order(1)
public class LinkContentRule implements ContentRule {

    private static final Pattern LINK = Pattern.compile(
            "(?i)\\bhttps?://[^\\s]+"
                    + "|\\bwww\\.[^\\s]+"
                    + "|(?<![@.\\w])(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\\.)+(?:com|net|org|io|co|app|dev|info|biz|me|xyz|uk|us|ca|au|in|de|fr|jp)(?:/[^\\s]*)?\\b");

    @Override
    public Optional<String> violation(String text) {
        if (LINK.matcher(text).find()) {
            return Optional.of("links are not allowed in stories");
        }
        return Optional.empty();
    }
}
