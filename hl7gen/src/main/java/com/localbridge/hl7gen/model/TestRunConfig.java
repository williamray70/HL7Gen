package com.localbridge.hl7gen.model;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Single source of truth for a complete test run configuration.
 * Use the Builder for fluent construction.
 */
public class TestRunConfig {
    // Facility
    private String facilityName;
    private String facilityId;
    private String sendingApplication;
    private String receivingApplication;
    private String receivingFacility;
    private String hl7Version;

    // Provider pool
    private int providerCount;

    // Scenarios
    private int scenarioCount;
    private Map<ScenarioType, Double> scenarioMix;
    private LocalDateTime startDate;
    private LocalDateTime endDate;

    // Segment flags
    private boolean includePv2;
    private boolean includeRol;
    private List<String> rolRoles;
    private boolean includeNk1;
    private int nk1Count;
    private boolean includeGt1;

    // Continuous test mode
    private boolean continuousModeEnabled;
    private int continuousTargetDurationMinutes;

    // Reproducibility
    private Long seed;  // null = random

    private TestRunConfig() {}

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private final TestRunConfig cfg = new TestRunConfig();

        public Builder() {
            // Defaults
            cfg.facilityName        = "Test Medical Center";
            cfg.facilityId          = "TESTMED";
            cfg.sendingApplication  = "LOCALBRIDGE";
            cfg.receivingApplication= "TEST_SYSTEM";
            cfg.receivingFacility   = "TEST_FACILITY";
            cfg.hl7Version          = "2.5.1";
            cfg.providerCount       = 20;
            cfg.scenarioCount       = 10;
            cfg.startDate           = LocalDateTime.now().withHour(7).withMinute(0).withSecond(0).withNano(0);
            cfg.endDate             = cfg.startDate.plusDays(30);
            cfg.includePv2          = true;
            cfg.includeRol          = true;
            cfg.rolRoles            = new ArrayList<>(Arrays.asList("AT", "RP"));
            cfg.includeNk1          = true;
            cfg.nk1Count            = 1;
            cfg.includeGt1          = false;
            cfg.continuousModeEnabled = false;
            cfg.continuousTargetDurationMinutes = 60;
            cfg.scenarioMix         = defaultScenarioMix();
        }

        public Builder facilityName(String v)         { cfg.facilityName = v; return this; }
        public Builder facilityId(String v)           { cfg.facilityId = v; return this; }
        public Builder sendingApplication(String v)   { cfg.sendingApplication = v; return this; }
        public Builder receivingApplication(String v) { cfg.receivingApplication = v; return this; }
        public Builder receivingFacility(String v)    { cfg.receivingFacility = v; return this; }
        public Builder hl7Version(String v)           { cfg.hl7Version = v; return this; }
        public Builder providerCount(int v)           { cfg.providerCount = v; return this; }
        public Builder scenarioCount(int v)           { cfg.scenarioCount = v; return this; }
        public Builder startDate(LocalDateTime v)     { cfg.startDate = v; return this; }
        public Builder endDate(LocalDateTime v)       { cfg.endDate = v; return this; }
        public Builder includePv2(boolean v)          { cfg.includePv2 = v; return this; }
        public Builder includeRol(boolean v)          { cfg.includeRol = v; return this; }
        public Builder rolRoles(List<String> v)       { cfg.rolRoles = v; return this; }
        public Builder includeNk1(boolean v)          { cfg.includeNk1 = v; return this; }
        public Builder nk1Count(int v)                { cfg.nk1Count = v; return this; }
        public Builder includeGt1(boolean v)          { cfg.includeGt1 = v; return this; }
        public Builder continuousModeEnabled(boolean v) { cfg.continuousModeEnabled = v; return this; }
        public Builder continuousTargetDurationMinutes(int v) { cfg.continuousTargetDurationMinutes = v; return this; }
        public Builder seed(Long v)                   { cfg.seed = v; return this; }
        public Builder scenarioMix(Map<ScenarioType,Double> v) { cfg.scenarioMix = v; return this; }

        public TestRunConfig build() { return cfg; }
    }

    public static Map<ScenarioType, Double> defaultScenarioMix() {
        Map<ScenarioType, Double> mix = new LinkedHashMap<>();
        mix.put(ScenarioType.INPATIENT_ADMISSION,  0.35);
        mix.put(ScenarioType.OUTPATIENT_VISIT,     0.30);
        mix.put(ScenarioType.EMERGENCY_ADMISSION,  0.15);
        mix.put(ScenarioType.LAB_ORDER,            0.10);
        mix.put(ScenarioType.RADIOLOGY_ORDER,      0.05);
        mix.put(ScenarioType.PATIENT_TRANSFER,     0.03);
        mix.put(ScenarioType.PATIENT_UPDATE,       0.01);
        mix.put(ScenarioType.SCHEDULED_APPOINTMENT,0.01);
        return mix;
    }

    // Getters
    public String getFacilityName()        { return facilityName; }
    public String getFacilityId()          { return facilityId; }
    public String getSendingApplication()  { return sendingApplication; }
    public String getReceivingApplication(){ return receivingApplication; }
    public String getReceivingFacility()   { return receivingFacility; }
    public String getHl7Version()          { return hl7Version; }
    public int    getProviderCount()       { return providerCount; }
    public int    getScenarioCount()       { return scenarioCount; }
    public Map<ScenarioType,Double> getScenarioMix() { return scenarioMix; }
    public LocalDateTime getStartDate()    { return startDate; }
    public LocalDateTime getEndDate()      { return endDate; }
    public boolean isIncludePv2()          { return includePv2; }
    public boolean isIncludeRol()          { return includeRol; }
    public List<String> getRolRoles()      { return rolRoles; }
    public boolean isIncludeNk1()          { return includeNk1; }
    public int    getNk1Count()            { return nk1Count; }
    public boolean isIncludeGt1()          { return includeGt1; }
    public boolean isContinuousModeEnabled() { return continuousModeEnabled; }
    public int    getContinuousTargetDurationMinutes() { return continuousTargetDurationMinutes; }
    public Long   getSeed()                { return seed; }

    // Setters (for UI binding)
    public void setFacilityName(String v)        { facilityName = v; }
    public void setFacilityId(String v)          { facilityId = v; }
    public void setSendingApplication(String v)  { sendingApplication = v; }
    public void setReceivingApplication(String v){ receivingApplication = v; }
    public void setReceivingFacility(String v)   { receivingFacility = v; }
    public void setHl7Version(String v)          { hl7Version = v; }
    public void setProviderCount(int v)          { providerCount = v; }
    public void setScenarioCount(int v)          { scenarioCount = v; }
    public void setStartDate(LocalDateTime v)    { startDate = v; }
    public void setEndDate(LocalDateTime v)      { endDate = v; }
    public void setIncludePv2(boolean v)         { includePv2 = v; }
    public void setIncludeRol(boolean v)         { includeRol = v; }
    public void setRolRoles(List<String> v)      { rolRoles = v; }
    public void setIncludeNk1(boolean v)         { includeNk1 = v; }
    public void setNk1Count(int v)               { nk1Count = v; }
    public void setIncludeGt1(boolean v)         { includeGt1 = v; }
    public void setContinuousModeEnabled(boolean v) { continuousModeEnabled = v; }
    public void setContinuousTargetDurationMinutes(int v) { continuousTargetDurationMinutes = v; }
    public void setSeed(Long v)                  { seed = v; }
    public void setScenarioMix(Map<ScenarioType,Double> v) { scenarioMix = v; }
}
