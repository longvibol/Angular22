package com.company.employees.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum EmployeeStatus {
    ACTIVE("active"), ON_LEAVE("on-leave"), TERMINATED("terminated");
    private final String value;
    EmployeeStatus(String value) { this.value = value; }
    @JsonValue public String value() { return value; }
    @JsonCreator public static EmployeeStatus from(String value) {
        for (var status : values()) if (status.value.equalsIgnoreCase(value)) return status;
        throw new IllegalArgumentException("Unsupported employee status: " + value);
    }
}
