package com.localbridge.hl7gen.model;

public enum ScenarioType {
    INPATIENT_ADMISSION("Inpatient Admission",
        "ADT A04 → A01 → ORM O01 → ORU R01 → ADT A03 → DFT P03"),
    OUTPATIENT_VISIT("Outpatient Visit",
        "ADT A04 → A01 → ADT A03"),
    EMERGENCY_ADMISSION("Emergency Admission",
        "ADT A04 → A01 → ORM O01 (STAT) → ORU R01 → ADT A03"),
    LAB_ORDER("Lab Order",
        "ORM O01 → ORU R01"),
    RADIOLOGY_ORDER("Radiology Order",
        "ORM O01 → ORU R01 (prelim) → ORU R01 (final)"),
    PATIENT_TRANSFER("Patient Transfer",
        "ADT A01 → ADT A02"),
    PATIENT_UPDATE("Patient Demographics Update",
        "ADT A08"),
    SCHEDULED_APPOINTMENT("Scheduled Appointment",
        "SIU S12");

    private final String displayName;
    private final String messageFlow;

    ScenarioType(String displayName, String messageFlow) {
        this.displayName = displayName;
        this.messageFlow = messageFlow;
    }

    public String getDisplayName() { return displayName; }
    public String getMessageFlow() { return messageFlow; }

    @Override
    public String toString() { return displayName; }
}
