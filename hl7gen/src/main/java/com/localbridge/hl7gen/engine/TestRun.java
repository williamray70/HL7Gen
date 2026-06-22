package com.localbridge.hl7gen.engine;

import com.localbridge.hl7gen.generator.*;
import com.localbridge.hl7gen.model.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.function.Consumer;

/**
 * Top-level orchestrator. Builds provider pool once, then runs all scenarios.
 */
public class TestRun {

    private static final String[] NK1_RELS = {"SPO","MTH","FTH","SIB","CHD","GRP","FND"};

    private final TestRunConfig    config;
    private final Random           rng;
    private final PersonGenerator  personGen;
    private final HL7MessageBuilder builder;
    public  final ProviderPool     providerPool;

    private final List<ScenarioType> scenarioTypes;
    private final double[]           scenarioWeights;

    public TestRun(TestRunConfig config) {
        this.config   = config;
        this.rng      = config.getSeed() != null ? new Random(config.getSeed()) : new Random();
        this.personGen = new PersonGenerator(config.getSeed());
        this.builder   = new HL7MessageBuilder(
            config.getSendingApplication(), config.getFacilityId(),
            config.getReceivingApplication(), config.getReceivingFacility(),
            config.getHl7Version());
        this.providerPool = ProviderPool.build(personGen, config.getProviderCount());

        // Build weighted scenario list
        Map<ScenarioType,Double> mix = config.getScenarioMix();
        this.scenarioTypes   = new ArrayList<>(mix.keySet());
        this.scenarioWeights = scenarioTypes.stream()
            .mapToDouble(mix::get).toArray();
    }

    /**
     * Execute all scenarios. Calls progressCallback(i) after each scenario
     * so the UI can update a progress bar.
     */
    public List<ScenarioResult> execute(Consumer<Integer> progressCallback) {
        List<LocalDateTime> times = distributeTimes(config.getScenarioCount());
        List<ScenarioResult> results = new ArrayList<>();
        for (int i = 0; i < config.getScenarioCount(); i++) {
            ScenarioType type = pickScenarioType();
            results.add(runScenario(i, type, times.get(i)));
            if (progressCallback != null) progressCallback.accept(i + 1);
        }
        return results;
    }

    /**
     * Generate a single scenario (for continuous test mode).
     * Picks a random scenario type and generates it with the given base time.
     *
     * @param index Scenario index (for patient ID generation)
     * @param baseTime Base timestamp for this scenario
     * @return Generated scenario with messages
     */
    public ScenarioResult generateSingleScenario(int index, LocalDateTime baseTime) {
        ScenarioType type = pickScenarioType();
        return runScenario(index, type, baseTime);
    }

    private ScenarioType pickScenarioType() {
        double r = rng.nextDouble();
        double cum = 0;
        for (int i = 0; i < scenarioTypes.size(); i++) {
            cum += scenarioWeights[i];
            if (r < cum) return scenarioTypes.get(i);
        }
        return scenarioTypes.get(0);
    }

    private List<LocalDateTime> distributeTimes(int count) {
        LocalDateTime start = config.getStartDate();
        LocalDateTime end   = config.getEndDate();
        long totalSeconds   = ChronoUnit.SECONDS.between(start, end);
        List<LocalDateTime> times = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            long offset = (totalSeconds * i / count) + (long)(rng.nextGaussian() * 1800);
            offset = Math.max(0, Math.min(totalSeconds, offset));
            LocalDateTime dt = start.plusSeconds(offset);
            int hour = dt.getHour();
            if (hour < 6)  dt = dt.withHour(6).withMinute(rng.nextInt(60));
            if (hour >= 22) dt = dt.withHour(21).withMinute(rng.nextInt(60));
            times.add(dt);
        }
        Collections.sort(times);
        return times;
    }

    private ScenarioResult runScenario(int index, ScenarioType type, LocalDateTime baseTime) {
        String pid = String.format("pt_%06d", index);

        // Patient — new per scenario
        Patient patient = personGen.generatePatient(pid, null, 18, 85, null);

        // NK1 — new per scenario, persists across messages
        List<Person> nk1List = new ArrayList<>();
        if (config.isIncludeNk1()) {
            for (int j = 0; j < config.getNk1Count(); j++) {
                nk1List.add(personGen.generatePerson(pid + "_nk" + j, null,
                    NK1_RELS[j % NK1_RELS.length], 20, 80, null));
            }
        }

        // Guarantor — new per scenario
        Person guarantor = null;
        if (config.isIncludeGt1()) {
            guarantor = personGen.generatePerson(pid + "_gt1", null, "SEL", 18, 80, null);
        }

        // Provider team — assigned from the shared pool (reused across scenarios)
        Map<String, Provider> team = providerPool.pickTeam(rng, config.getRolRoles());

        // Timeline
        TimingGenerator timing = new TimingGenerator(baseTime);
        List<TimelineEvent> timeline = timing.generate(type);

        // Messages
        List<String> messages = new ArrayList<>();
        for (TimelineEvent ev : timeline) {
            try {
                String msg = builder.build(patient, ev, nk1List, guarantor, team,
                    config.isIncludePv2(), config.isIncludeRol(), config.getRolRoles(),
                    config.isIncludeNk1(), config.isIncludeGt1());
                messages.add(msg);
            } catch (Exception e) {
                System.err.println("WARN scenario " + index + " " + ev.label() + ": " + e.getMessage());
            }
        }

        return new ScenarioResult(index, type, patient, nk1List, guarantor, team, timeline, messages);
    }
}
