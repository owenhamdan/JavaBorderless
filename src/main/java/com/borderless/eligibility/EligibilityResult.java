package com.borderless.eligibility;

import java.util.List;
import java.util.Objects;

public final class EligibilityResult {
    private final Status status;
    private final List<String> reasons;

    public EligibilityResult(Status status, List<String> reasons) {
        this.status = Objects.requireNonNull(status, "status");
        this.reasons = List.copyOf(reasons);
        if (this.reasons.isEmpty() || this.reasons.stream().anyMatch(String::isBlank)) {
            throw new IllegalArgumentException("At least one nonblank reason is required");
        }
    }

    public Status getStatus() {
        return status;
    }

    public List<String> getReasons() {
        return reasons;
    }
}
