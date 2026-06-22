package com.localbridge.hl7gen.generator;

import com.localbridge.hl7gen.model.*;
import java.time.LocalDate;
import java.util.*;

/**
 * Generates fake but realistic demographics for Person, Patient, and Provider roles.
 * Uses ethnicity-aware name sets with real-world first-name mixing probabilities.
 * Cached by ID for consistent identity across a scenario.
 */
public class PersonGenerator {

    private final Random rng;
    private final Map<String, Person>   personCache   = new HashMap<>();
    private final Map<String, Patient>  patientCache  = new HashMap<>();
    private final Map<String, Provider> providerCache = new HashMap<>();

    // ── Reference data ────────────────────────────────────────────────────────

    private static final String[][] CITIES_BY_STATE = {
        {"AL","Birmingham","Montgomery","Huntsville","Mobile","Tuscaloosa","Hoover","Irondale"},
        {"GA","Atlanta","Savannah","Augusta","Columbus","Macon","Athens"},
        {"TN","Nashville","Memphis","Knoxville","Chattanooga","Clarksville"},
        {"MS","Jackson","Gulfport","Southaven","Hattiesburg","Biloxi"},
        {"FL","Jacksonville","Miami","Tampa","Orlando","St. Petersburg"},
        {"TX","Houston","San Antonio","Dallas","Austin","Fort Worth"},
        {"OH","Columbus","Cleveland","Cincinnati","Toledo","Akron"},
        {"PA","Philadelphia","Pittsburgh","Allentown","Erie","Reading"},
        {"NY","New York","Buffalo","Rochester","Yonkers","Syracuse"},
        {"IL","Chicago","Aurora","Joliet","Naperville","Rockford"},
        {"NC","Charlotte","Raleigh","Greensboro","Durham","Winston-Salem"},
        {"VA","Virginia Beach","Norfolk","Chesapeake","Richmond"},
        {"KY","Louisville","Lexington","Bowling Green","Owensboro"},
        {"SC","Columbia","Charleston","Greenville","Rock Hill"},
        {"AR","Little Rock","Fort Smith","Fayetteville","Springdale"}
    };

    private static final Map<String,String> ZIP_PREFIXES = Map.ofEntries(
        Map.entry("AL","35"), Map.entry("GA","30"), Map.entry("TN","37"),
        Map.entry("MS","39"), Map.entry("FL","32"), Map.entry("TX","75"),
        Map.entry("OH","43"), Map.entry("PA","15"), Map.entry("NY","10"),
        Map.entry("IL","60"), Map.entry("NC","27"), Map.entry("VA","23"),
        Map.entry("KY","40"), Map.entry("SC","29"), Map.entry("AR","72")
    );

    private static final String[] STREETS = {
        "Oak Street","Maple Avenue","Cedar Lane","Pine Street","Elm Avenue",
        "Washington Boulevard","Lincoln Drive","Jefferson Street","Park Avenue",
        "Lake Drive","River Road","Hill Street","Valley Road","Forest Lane",
        "Sunset Boulevard","Spring Street","Church Road","Mill Road","Brook Lane",
        "Highland Avenue","Meadow Drive","Willow Way","Ridge Road","Summit Drive",
        "Fairview Avenue","Pleasant Street","Woodland Drive","Heritage Drive",
        "Hickory Court","Dogwood Circle","Magnolia Street","Peachtree Road"
    };

    private static final String[][] EMPLOYERS = {
        {"Walmart Inc","702 SW 8th Street^^Bentonville^AR^72712^USA"},
        {"Amazon.com Inc","410 Terry Ave N^^Seattle^WA^98109^USA"},
        {"Baptist Health","900 Montclair Rd^^Birmingham^AL^35213^USA"},
        {"UAB Medicine","1720 2nd Ave S^^Birmingham^AL^35233^USA"},
        {"Publix Super Markets","3300 Publix Corporate Pkwy^^Lakeland^FL^33811^USA"},
        {"Regions Bank","1900 5th Ave N^^Birmingham^AL^35203^USA"},
        {"AT&T Inc","208 S Akard St^^Dallas^TX^75202^USA"},
        {"Retired",""},{"Self-Employed",""},{"Unknown",""}
    };

    private static final String[][] INSURANCE = {
        {"Blue Cross Blue Shield","BCBS"},{"Aetna Health","AETNA"},
        {"United Healthcare","UHC"},{"Cigna Healthcare","CIGNA"},
        {"Humana Inc","HUMANA"},{"Medicare Part A/B","MEDICARE"},
        {"Medicaid","MEDICAID"},{"Tricare","TRICARE"},
        {"Kaiser Permanente","KAISER"},{"Anthem Blue Cross","ANTHEM"}
    };

    private static final String[][] SPECIALTIES = {
        {"Internal Medicine","207R00000X","General Medicine"},
        {"Family Medicine","207Q00000X","General Medicine"},
        {"Emergency Medicine","207P00000X","Emergency Services"},
        {"Hospitalist Medicine","208M00000X","General Medicine"},
        {"General Surgery","208600000X","Surgical Services"},
        {"Cardiology","207RC0000X","Cardiology Services"},
        {"Pulmonology","207RP1001X","Critical Care"},
        {"Neurology","2084N0400X","General Medicine"},
        {"Orthopedics","207X00000X","Surgical Services"},
        {"Oncology","207RX0202X","Oncology Services"},
        {"Gastroenterology","207RG0100X","General Medicine"},
        {"Nephrology","207RN0300X","General Medicine"},
        {"Radiology","2085R0202X","Radiology"},
        {"Anesthesiology","207L00000X","Surgical Services"},
        {"Obstetrics/Gynecology","207V00000X","Women's Health"},
        {"Pediatrics","208000000X","Pediatric Services"},
        {"Psychiatry","2084P0800X","Behavioral Health"},
        {"Infectious Disease","207RI0200X","General Medicine"},
        {"Hematology","207RH0000X","Oncology Services"},
        {"Rheumatology","207RR0500X","General Medicine"}
    };

    private static final String[][] CREDENTIALS = {
        {"MD","A",},{"MD","A"},{"MD","A"},{"MD","A"},{"MD","A"}, // weighted 5x
        {"DO","B"},{"DO","B"},                                     // 2x
        {"NP","M"},{"NP","M"},                                     // 2x
        {"PA","F"},{"PharmD",""}                                   // 1x each
    };

    // ── Constructor ───────────────────────────────────────────────────────────

    public PersonGenerator(Long seed) {
        this.rng = (seed != null) ? new Random(seed) : new Random();
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public Person generatePerson(String personId, String sex,
                                 String relationshipCode, int minAge, int maxAge,
                                 String ethnicity) {
        if (personId != null && personCache.containsKey(personId))
            return personCache.get(personId);
        Person p = buildPerson(sex, relationshipCode, minAge, maxAge, ethnicity);
        if (personId != null) personCache.put(personId, p);
        return p;
    }

    public Patient generatePatient(String patientId, String sex,
                                   int minAge, int maxAge, String ethnicity) {
        if (patientId != null && patientCache.containsKey(patientId))
            return patientCache.get(patientId);
        Person person   = buildPerson(sex, "UNK", minAge, maxAge, ethnicity);
        Patient patient = wrapAsPatient(person);
        if (patientId != null) patientCache.put(patientId, patient);
        return patient;
    }

    public Provider generateProvider(String providerId, String sex, String ethnicity,
                                     String specialty, String credentials, String roleCode,
                                     int minAge, int maxAge) {
        if (providerId != null && providerCache.containsKey(providerId))
            return providerCache.get(providerId);
        Person person    = buildPerson(sex, "UNK", minAge, maxAge, ethnicity);
        Provider provider = wrapAsProvider(person, specialty, credentials, roleCode);
        if (providerId != null) providerCache.put(providerId, provider);
        return provider;
    }

    // ── Name picking ──────────────────────────────────────────────────────────

    private String pickEthnicity(String forced) {
        if (forced != null && !forced.isEmpty()) return forced;
        double r = rng.nextDouble();
        double cum = 0;
        for (int i = 0; i < NameSets.ETHNICITIES.length; i++) {
            cum += NameSets.ETHNICITY_WEIGHTS[i];
            if (r < cum) return NameSets.ETHNICITIES[i];
        }
        return "caucasian";
    }

    private String pickFirstName(String lastEthnicity, String sex) {
        double ownProb = NameSets.FIRST_NAME_OWN_PROBABILITY.getOrDefault(lastEthnicity, 0.85);
        String source  = (rng.nextDouble() < ownProb) ? lastEthnicity : pickOtherEthnicity(lastEthnicity);
        String[] names = "F".equals(sex) ? NameSets.getFemaleNames(source) : NameSets.getMaleNames(source);
        return names[rng.nextInt(names.length)];
    }

    private String pickMiddleName(String lastEthnicity) {
        if (rng.nextDouble() < 0.30) return null;
        String source  = (rng.nextDouble() < NameSets.FIRST_NAME_OWN_PROBABILITY.getOrDefault(lastEthnicity,0.85))
                         ? lastEthnicity : pickOtherEthnicity(lastEthnicity);
        String[] names = NameSets.getMiddleNames(source);
        return names[rng.nextInt(names.length)];
    }

    private String pickOtherEthnicity(String exclude) {
        List<String> others = new ArrayList<>();
        double[] weights    = new double[NameSets.ETHNICITIES.length - 1];
        int wi = 0;
        for (int i = 0; i < NameSets.ETHNICITIES.length; i++) {
            if (!NameSets.ETHNICITIES[i].equals(exclude)) {
                others.add(NameSets.ETHNICITIES[i]);
                weights[wi++] = NameSets.ETHNICITY_WEIGHTS[i];
            }
        }
        double r = rng.nextDouble() * Arrays.stream(weights).sum();
        double cum = 0;
        for (int i = 0; i < others.size(); i++) {
            cum += weights[i];
            if (r < cum) return others.get(i);
        }
        return others.get(0);
    }

    // ── Person builder ────────────────────────────────────────────────────────

    private Person buildPerson(String sex, String relCode, int minAge, int maxAge, String ethnicity) {
        if (sex == null || sex.isEmpty()) sex = rng.nextBoolean() ? "M" : "F";
        String eth      = pickEthnicity(ethnicity);
        String[] lasts  = NameSets.getLastNames(eth);
        String lastName = lasts[rng.nextInt(lasts.length)];
        String firstName = pickFirstName(eth, sex);
        String middleName = pickMiddleName(eth);

        int daysOld = minAge * 365 + rng.nextInt((maxAge - minAge) * 365);
        LocalDate dob = LocalDate.now().minusDays(daysOld);

        String ssn = String.format("900-%02d-%04d", rng.nextInt(90) + 10, rng.nextInt(9000) + 1000);

        String[] stateRow = CITIES_BY_STATE[rng.nextInt(CITIES_BY_STATE.length)];
        String state  = stateRow[0];
        String city   = stateRow[1 + rng.nextInt(stateRow.length - 1)];
        String zip    = ZIP_PREFIXES.getOrDefault(state,"35") + String.format("%03d", rng.nextInt(900) + 100);
        String addr   = (rng.nextInt(9900) + 100) + " " + STREETS[rng.nextInt(STREETS.length)];

        String phoneHome = phone();
        String phoneWork = rng.nextDouble() > 0.35 ? phone() : null;

        String[] emp = EMPLOYERS[rng.nextInt(EMPLOYERS.length)];
        String empName = emp[0].equals("Unknown") || emp[0].isEmpty() ? null : emp[0];
        String empAddr = emp[1].isEmpty() ? null : emp[1];

        return new Person(firstName, lastName, middleName, dob, sex, ssn,
                          addr, city, state, zip, phoneHome, phoneWork,
                          empName, empAddr, relCode);
    }

    private Patient wrapAsPatient(Person person) {
        String[] raceEntry = NameSets.getRaceCode(inferEthnicity(person.getLastName()));
        String[] ins       = INSURANCE[rng.nextInt(INSURANCE.length)];
        String insId       = ins[1] + (rng.nextInt(900_000_000) + 100_000_000);
        String insGroup    = "GRP" + (rng.nextInt(90_000) + 10_000);
        Provider attending = wrapAsProvider(buildPerson(null,"UNK",28,70,null), null, null, "AT");

        return new Patient(person,
            "MRN" + (rng.nextInt(9_000_000) + 1_000_000),
            "ACC" + (rng.nextInt(90_000_000) + 10_000_000),
            "VIS" + (rng.nextInt(90_000_000) + 10_000_000),
            ins[0], insId, insGroup,
            attending, raceEntry[0], raceEntry[1]);
    }

    private Provider wrapAsProvider(Person person, String specialty, String credentials, String roleCode) {
        String[] cred;
        if (credentials != null && !credentials.isEmpty()) {
            cred = new String[]{credentials, "A"};
        } else {
            cred = CREDENTIALS[rng.nextInt(CREDENTIALS.length)];
        }
        String[] spec;
        if (specialty != null && !specialty.isEmpty()) {
            spec = Arrays.stream(SPECIALTIES)
                         .filter(s -> s[0].equalsIgnoreCase(specialty))
                         .findFirst()
                         .orElse(SPECIALTIES[rng.nextInt(SPECIALTIES.length)]);
        } else {
            spec = SPECIALTIES[rng.nextInt(SPECIALTIES.length)];
        }
        if (roleCode == null || roleCode.isEmpty()) roleCode = "AT";

        String npi = "1" + String.format("%09d", rng.nextInt(1_000_000_000));
        String dea = null;
        if (!cred[1].isEmpty()) {
            dea = cred[1] + (char)('A' + rng.nextInt(22)) + String.format("%07d", rng.nextInt(10_000_000));
        }
        return new Provider(person, npi, dea, cred[0], spec[0], spec[2], roleCode);
    }

    private String inferEthnicity(String lastName) {
        for (String eth : NameSets.ETHNICITIES) {
            for (String name : NameSets.getLastNames(eth)) {
                if (name.equals(lastName)) return eth;
            }
        }
        return pickEthnicity(null);
    }

    private String phone() {
        return String.format("(%03d)%03d-%04d",
            rng.nextInt(800) + 200, rng.nextInt(800) + 200, rng.nextInt(10000));
    }
}
