package dev.decoder.rejectr.validation;

import java.util.Optional;

public interface ContentRule {

    Optional<String> violation(String text);
}
