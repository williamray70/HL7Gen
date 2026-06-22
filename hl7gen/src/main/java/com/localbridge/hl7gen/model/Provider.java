package com.localbridge.hl7gen.model;

/**
 * A Person in a clinical provider role.
 * Adds NPI, DEA, credentials, specialty, department, and role code.
 * Provides hl7Xcn() for use in PV1-7/8/9, ORC-12, OBR-16, ROL-4.
 */
public class Provider {
    private final Person person;
    private final String npi;
    private final String dea;         // may be null (non-prescribers)
    private final String credentials; // MD, DO, NP, PA, RN, etc.
    private final String specialty;
    private final String department;
    private final String roleCode;    // HL7 Table 0443: AT, RP, CP, AD, OR, PI

    public Provider(Person person, String npi, String dea,
                    String credentials, String specialty,
                    String department, String roleCode) {
        this.person      = person;
        this.npi         = npi;
        this.dea         = dea;
        this.credentials = credentials;
        this.specialty   = specialty;
        this.department  = department;
        this.roleCode    = roleCode;
    }

    /**
     * Full XCN format:
     *   NPI^last^first^middle^^credentials^^^^^^^NPI
     * Used in PV1-7, PV1-8, PV1-9, ORC-12, OBR-16, ROL-4
     */
    public String hl7Xcn() {
        String mid = (person.getMiddleName() != null) ? person.getMiddleName() : "";
        return npi + "^" + person.getLastName() + "^" + person.getFirstName()
               + "^" + mid + "^^" + credentials + "^^^^^^^NPI";
    }

    /** Compact XCN for contexts that prefer brevity */
    public String hl7XcnShort() {
        return npi + "^" + person.getLastName() + "^" + person.getFirstName();
    }

    public String getFullName() {
        String mid = (person.getMiddleName() != null)
                     ? " " + person.getMiddleName() : "";
        return person.getFirstName() + mid + " " + person.getLastName()
               + ", " + credentials;
    }

    public String roleDescription() {
        return switch (roleCode) {
            case "AT" -> "Attending";
            case "RP" -> "Referring";
            case "CP" -> "Consulting";
            case "AD" -> "Admitting";
            case "OR" -> "Ordering";
            case "PI" -> "Primary Interpreter";
            case "TN" -> "Transcriptionist";
            default   -> roleCode;
        };
    }

    // Getters
    public Person   getPerson()      { return person; }
    public String   getNpi()         { return npi; }
    public String   getDea()         { return dea; }
    public String   getCredentials() { return credentials; }
    public String   getSpecialty()   { return specialty; }
    public String   getDepartment()  { return department; }
    public String   getRoleCode()    { return roleCode; }
    public String   getFirstName()   { return person.getFirstName(); }
    public String   getLastName()    { return person.getLastName(); }
}
