package com.rubsaltech.smartdine.menu.modifier;

import com.rubsaltech.smartdine.common.exception.BadRequestException;
import java.util.List;

public class InvalidModifierSelectionException extends BadRequestException {
    private final List<String> problems;

    public InvalidModifierSelectionException(List<String> problems) {
        super(String.join("; ", problems));
        this.problems = List.copyOf(problems);
    }

    public List<String> problems() {
        return problems;
    }
}
