package com.rubsaltech.smartdine.menu;

public enum ModifierRuleType {
    /** The two options can never be selected together (symmetric). */
    EXCLUDES,
    /** The option can only be selected when the target option is selected too. */
    REQUIRES
}
