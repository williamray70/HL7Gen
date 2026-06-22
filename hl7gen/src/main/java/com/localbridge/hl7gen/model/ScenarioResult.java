package com.localbridge.hl7gen.model;

import java.util.*;

public class ScenarioResult {
    private final int scenarioIndex;
    private final ScenarioType scenarioType;
    private final Patient patient;
    private final List<Person> nextOfKin;
    private final Person guarantor;
    private final Map<String, Provider> providerTeam;  // role -> Provider
    private final List<TimelineEvent> timeline;
    private final List<String> messages;

    public ScenarioResult(int scenarioIndex, ScenarioType scenarioType,
                          Patient patient, List<Person> nextOfKin, Person guarantor,
                          Map<String, Provider> providerTeam,
                          List<TimelineEvent> timeline, List<String> messages) {
        this.scenarioIndex = scenarioIndex;
        this.scenarioType  = scenarioType;
        this.patient       = patient;
        this.nextOfKin     = nextOfKin;
        this.guarantor     = guarantor;
        this.providerTeam  = providerTeam;
        this.timeline      = timeline;
        this.messages      = messages;
    }

    public String summaryLine() {
        String team = providerTeam.entrySet().stream()
            .map(e -> e.getKey() + ":" + e.getValue().getLastName())
            .reduce((a, b) -> a + " " + b).orElse("");
        return String.format("[%04d] %s — %s (MRN: %s) [%s]",
            scenarioIndex, scenarioType.getDisplayName(),
            patient.getDisplayName(), patient.getMrn(), team);
    }

    public int getScenarioIndex()          { return scenarioIndex; }
    public ScenarioType getScenarioType()  { return scenarioType; }
    public Patient getPatient()            { return patient; }
    public List<Person> getNextOfKin()     { return nextOfKin; }
    public Person getGuarantor()           { return guarantor; }
    public Map<String,Provider> getProviderTeam() { return providerTeam; }
    public List<TimelineEvent> getTimeline() { return timeline; }
    public List<String> getMessages()      { return messages; }
    public int getMessageCount()           { return messages.size(); }
}
