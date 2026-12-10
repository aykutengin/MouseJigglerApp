package org.engin;

public enum JigglerMode {
    INFINITE("Infinite"),
    FOR_DURATION("For Duration"),
    BETWEEN_HOURS("Between Hours");

    private final String displayName;

    JigglerMode(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
