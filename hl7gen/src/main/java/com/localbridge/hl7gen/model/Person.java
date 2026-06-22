package com.localbridge.hl7gen.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Core demographics shared by every human in an HL7 message.
 * Role is determined by which segment is built from this object.
 */
public class Person {
    private final String firstName;
    private final String lastName;
    private final String middleName;   // may be null
    private final LocalDate dob;
    private final String sex;          // M, F, U
    private final String ssn;          // Always 900-xx-xxxx
    private final String addressLine1;
    private final String city;
    private final String state;
    private final String zipCode;
    private final String phoneHome;
    private final String phoneWork;    // may be null
    private final String employerName; // may be null
    private final String employerAddress; // may be null
    private String relationshipCode;   // HL7 Table 0063

    public Person(String firstName, String lastName, String middleName,
                  LocalDate dob, String sex, String ssn,
                  String addressLine1, String city, String state, String zipCode,
                  String phoneHome, String phoneWork,
                  String employerName, String employerAddress,
                  String relationshipCode) {
        this.firstName       = firstName;
        this.lastName        = lastName;
        this.middleName      = middleName;
        this.dob             = dob;
        this.sex             = sex;
        this.ssn             = ssn;
        this.addressLine1    = addressLine1;
        this.city            = city;
        this.state           = state;
        this.zipCode         = zipCode;
        this.phoneHome       = phoneHome;
        this.phoneWork       = phoneWork;
        this.employerName    = employerName;
        this.employerAddress = employerAddress;
        this.relationshipCode = relationshipCode;
    }

    /** XPN format: last^first^middle */
    public String hl7Name() {
        if (middleName != null && !middleName.isEmpty())
            return lastName + "^" + firstName + "^" + middleName;
        return lastName + "^" + firstName;
    }

    /** DTM format: YYYYMMDD */
    public String hl7Dob() {
        return dob.format(DateTimeFormatter.ofPattern("yyyyMMdd"));
    }

    /** XAD format for PID-11, NK1-4, GT1-5 */
    public String hl7Address() {
        return addressLine1 + "^^" + city + "^" + state + "^" + zipCode + "^USA";
    }

    public String relationshipDescription() {
        return switch (relationshipCode) {
            case "SPO" -> "Spouse";
            case "MTH" -> "Mother";
            case "FTH" -> "Father";
            case "SIB" -> "Sibling";
            case "CHD" -> "Child";
            case "GRP" -> "Grandparent";
            case "EMP" -> "Employer";
            case "FND" -> "Friend";
            case "SEL" -> "Self";
            default    -> "Unknown";
        };
    }

    // Getters
    public String getFirstName()       { return firstName; }
    public String getLastName()        { return lastName; }
    public String getMiddleName()      { return middleName; }
    public LocalDate getDob()          { return dob; }
    public String getSex()             { return sex; }
    public String getSsn()             { return ssn; }
    public String getAddressLine1()    { return addressLine1; }
    public String getCity()            { return city; }
    public String getState()           { return state; }
    public String getZipCode()         { return zipCode; }
    public String getPhoneHome()       { return phoneHome; }
    public String getPhoneWork()       { return phoneWork; }
    public String getEmployerName()    { return employerName; }
    public String getEmployerAddress() { return employerAddress; }
    public String getRelationshipCode(){ return relationshipCode; }
    public void setRelationshipCode(String code) { this.relationshipCode = code; }

    public String getDisplayName() {
        if (middleName != null && !middleName.isEmpty())
            return firstName + " " + middleName + " " + lastName;
        return firstName + " " + lastName;
    }
}
