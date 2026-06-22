package com.localbridge.hl7gen.viewer;

import java.util.*;

/**
 * Parses a raw HL7 v2.x pipe-delimited message into structured segments and fields.
 */
public class HL7Parser {

    public static class ParsedField {
        private final int    position;    // 1-based
        private final String rawValue;
        private final String segmentId;

        public ParsedField(String segmentId, int position, String rawValue) {
            this.segmentId = segmentId;
            this.position  = position;
            this.rawValue  = rawValue;
        }

        public int    getPosition()  { return position; }
        public String getRawValue()  { return rawValue; }
        public String getSegmentId() { return segmentId; }
        public boolean isEmpty()     { return rawValue == null || rawValue.isEmpty(); }

        /** Field label: "MSH-7" */
        public String label() { return segmentId + "-" + position; }
    }

    public static class ParsedSegment {
        private final String             id;
        private final List<ParsedField>  fields;
        private final HL7SegmentDef      def;

        public ParsedSegment(String id, List<ParsedField> fields) {
            this.id     = id;
            this.fields = fields;
            this.def    = HL7Definitions.getSegment(id);
        }

        public String            getId()     { return id; }
        public List<ParsedField> getFields() { return fields; }
        public HL7SegmentDef     getDef()    { return def; }

        public ParsedField getField(int pos) {
            return fields.stream()
                .filter(f -> f.getPosition() == pos)
                .findFirst().orElse(null);
        }
    }

    public static class ParsedMessage {
        private final List<ParsedSegment> segments;
        private final String              rawMessage;

        public ParsedMessage(List<ParsedSegment> segments, String rawMessage) {
            this.segments   = segments;
            this.rawMessage = rawMessage;
        }

        public List<ParsedSegment> getSegments()   { return segments; }
        public String              getRawMessage()  { return rawMessage; }

        /** Returns the MSH-9 message type string, e.g. "ADT^A01" */
        public String getMessageType() {
            return segments.stream()
                .filter(s -> "MSH".equals(s.getId()))
                .findFirst()
                .map(msh -> {
                    ParsedField f9 = msh.getField(9);
                    return f9 != null ? f9.getRawValue() : "UNKNOWN";
                })
                .orElse("UNKNOWN");
        }
    }

    /**
     * Parse a raw HL7 v2.x message string.
     * Handles both \r and \n as segment separators.
     * For MSH, field 1 is the separator char itself, field 2 is encoding chars.
     */
    public static ParsedMessage parse(String rawMessage) {
        if (rawMessage == null || rawMessage.isBlank()) {
            return new ParsedMessage(List.of(), rawMessage);
        }

        // Normalize line endings
        String normalized = rawMessage.replace("\r\n", "\r").replace('\n', '\r');
        String[] lines    = normalized.split("\r");

        List<ParsedSegment> segments = new ArrayList<>();
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;
            ParsedSegment seg = parseSegment(line);
            if (seg != null) segments.add(seg);
        }

        return new ParsedMessage(segments, rawMessage);
    }

    private static ParsedSegment parseSegment(String line) {
        if (line.length() < 3) return null;
        String segId = line.substring(0, 3).toUpperCase();

        List<ParsedField> fields = new ArrayList<>();

        if ("MSH".equals(segId)) {
            // MSH is special: MSH-1 = field separator '|', MSH-2 = encoding chars
            // The line is: MSH|^~\&|...
            if (line.length() < 4) return new ParsedSegment(segId, fields);
            char fieldSep = line.charAt(3); // always '|'

            // MSH-1: the field separator character itself
            fields.add(new ParsedField(segId, 1, String.valueOf(fieldSep)));

            String[] parts = line.substring(4).split("\\" + fieldSep, -1);
            // parts[0] = MSH-2 (encoding chars), parts[1] = MSH-3, etc.
            for (int i = 0; i < parts.length; i++) {
                fields.add(new ParsedField(segId, i + 2, parts[i]));
            }
        } else {
            // Standard segment: first token is segment ID, then fields
            String[] parts = line.split("\\|", -1);
            // parts[0] = segment ID, parts[1..n] = fields 1..n
            for (int i = 1; i < parts.length; i++) {
                fields.add(new ParsedField(segId, i, parts[i]));
            }
        }

        return new ParsedSegment(segId, fields);
    }
}
