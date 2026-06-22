package com.localbridge.hl7gen.viewer;

import java.util.Map;

/**
 * Describes an HL7 segment type — its name, color category, purpose, and fields.
 */
public class HL7SegmentDef {

    public enum Category {
        HEADER,     // MSH, EVN
        PATIENT,    // PID, NK1
        VISIT,      // PV1, PV2, ROL
        FINANCIAL,  // GT1, IN1, IN2, FT1, DFT
        ORDER,      // ORC, OBR
        RESULT,     // OBX, NTE
        SCHEDULING, // SCH, SIU
        UNKNOWN
    }

    private final String   id;           // e.g. "MSH"
    private final String   name;         // e.g. "Message Header"
    private final Category category;
    private final String   description;  // One-sentence purpose
    private final Map<Integer, HL7FieldDef> fields;

    public HL7SegmentDef(String id, String name, Category category,
                         String description, Map<Integer, HL7FieldDef> fields) {
        this.id          = id;
        this.name        = name;
        this.category    = category;
        this.description = description;
        this.fields      = fields;
    }

    public String   getId()          { return id; }
    public String   getName()        { return name; }
    public Category getCategory()    { return category; }
    public String   getDescription() { return description; }

    /** Returns the field definition for position (1-based), or null if not defined. */
    public HL7FieldDef getField(int position) {
        return fields.get(position);
    }

    /** Returns the CSS style class for this segment's category. */
    public String categoryStyleClass() {
        return switch (category) {
            case HEADER     -> "seg-header";
            case PATIENT    -> "seg-patient";
            case VISIT      -> "seg-visit";
            case FINANCIAL  -> "seg-financial";
            case ORDER      -> "seg-order";
            case RESULT     -> "seg-result";
            case SCHEDULING -> "seg-scheduling";
            default         -> "seg-unknown";
        };
    }
}
