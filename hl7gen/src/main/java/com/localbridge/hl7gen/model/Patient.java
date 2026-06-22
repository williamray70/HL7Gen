package com.localbridge.hl7gen.model;

/**
 * A Person in the patient role, extended with MRN, account number,
 * visit number, insurance, attending provider, and race code.
 */
public class Patient {
    private final Person   person;
    private final String   mrn;
    private final String   accountNumber;
    private final String   visitNumber;
    private final String   insuranceName;
    private final String   insuranceId;
    private final String   insuranceGroup;
    private final Provider attending;
    private final String   raceCode;
    private final String   raceName;

    public Patient(Person person, String mrn, String accountNumber, String visitNumber,
                   String insuranceName, String insuranceId, String insuranceGroup,
                   Provider attending, String raceCode, String raceName) {
        this.person         = person;
        this.mrn            = mrn;
        this.accountNumber  = accountNumber;
        this.visitNumber    = visitNumber;
        this.insuranceName  = insuranceName;
        this.insuranceId    = insuranceId;
        this.insuranceGroup = insuranceGroup;
        this.attending      = attending;
        this.raceCode       = raceCode;
        this.raceName       = raceName;
    }

    // Delegate display helpers to Person
    public String hl7Name()    { return person.hl7Name(); }
    public String hl7Dob()     { return person.hl7Dob(); }
    public String hl7Address() { return person.hl7Address(); }

    public String getDisplayName() { return person.getDisplayName(); }

    // Getters
    public Person   getPerson()         { return person; }
    public String   getMrn()            { return mrn; }
    public String   getAccountNumber()  { return accountNumber; }
    public String   getVisitNumber()    { return visitNumber; }
    public String   getInsuranceName()  { return insuranceName; }
    public String   getInsuranceId()    { return insuranceId; }
    public String   getInsuranceGroup() { return insuranceGroup; }
    public Provider getAttending()      { return attending; }
    public String   getRaceCode()       { return raceCode; }
    public String   getRaceName()       { return raceName; }
    public String   getFirstName()      { return person.getFirstName(); }
    public String   getLastName()       { return person.getLastName(); }
    public String   getSex()            { return person.getSex(); }
    public String   getSsn()            { return person.getSsn(); }
    public String   getPhoneHome()      { return person.getPhoneHome(); }
    public String   getPhoneWork()      { return person.getPhoneWork(); }
}
