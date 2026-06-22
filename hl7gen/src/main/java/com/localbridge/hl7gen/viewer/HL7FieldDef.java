package com.localbridge.hl7gen.viewer;

/**
 * Describes a single field within an HL7 segment.
 */
public class HL7FieldDef {
    private final int    position;    // 1-based field index
    private final String name;        // e.g. "Patient Name"
    private final String dataType;    // e.g. "XPN", "CWE", "ST", "NM"
    private final String optionality; // R=Required, O=Optional, C=Conditional, B=Backward-compatible
    private final String description; // Human-readable description with component breakdown
    private final String table;       // HL7 table reference if coded, e.g. "HL70001" or ""

    public HL7FieldDef(int position, String name, String dataType,
                       String optionality, String description, String table) {
        this.position    = position;
        this.name        = name;
        this.dataType    = dataType;
        this.optionality = optionality;
        this.description = description;
        this.table       = table;
    }

    public HL7FieldDef(int position, String name, String dataType,
                       String optionality, String description) {
        this(position, name, dataType, optionality, description, "");
    }

    public int    getPosition()    { return position; }
    public String getName()        { return name; }
    public String getDataType()    { return dataType; }
    public String getOptionality() { return optionality; }
    public String getDescription() { return description; }
    public String getTable()       { return table; }

    public String optionalityLabel() {
        return switch (optionality) {
            case "R" -> "Required";
            case "O" -> "Optional";
            case "C" -> "Conditional";
            case "B" -> "Backward Compatible";
            default  -> optionality;
        };
    }
}
