package com.localbridge.hl7gen.generator;

import com.localbridge.hl7gen.model.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class HL7MessageBuilder {

    private static final DateTimeFormatter HL7_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Random RNG = new Random();
    private final AtomicInteger msgCounter = new AtomicInteger(1);

    private final String sendingApp;
    private final String sendingFacility;
    private final String receivingApp;
    private final String receivingFacility;
    private final String hl7Version;

    // Lab panels: service_id -> rows of {loinc, name, system, type, lo, hi, unit, ref}
    private static final Map<String, String[][]> LAB_PANELS = new LinkedHashMap<>();
    static {
        LAB_PANELS.put("85025^Complete Blood Count^LN", new String[][]{
            {"6690-2","WBC","LN","NM","4.5","11.0","10*3/uL","4.5-11.0"},
            {"789-8","RBC","LN","NM","4.2","5.8","10*6/uL","4.20-5.80"},
            {"718-7","HGB","LN","NM","12.0","17.5","g/dL","12.0-17.5"},
            {"4544-3","HCT","LN","NM","36.0","52.0","%","36.0-52.0"},
            {"787-2","MCV","LN","NM","80.0","100.0","fL","80.0-100.0"},
            {"785-6","MCH","LN","NM","27.0","33.0","pg","27.0-33.0"},
            {"777-3","PLT","LN","NM","150.0","400.0","10*3/uL","150-400"}
        });
        LAB_PANELS.put("24323-8^Basic Metabolic Panel^LN", new String[][]{
            {"2345-7","Glucose","LN","NM","70.0","110.0","mg/dL","70-110"},
            {"38483-4","Creatinine","LN","NM","0.6","1.2","mg/dL","0.6-1.2"},
            {"3094-0","BUN","LN","NM","7.0","20.0","mg/dL","7-20"},
            {"2823-3","Potassium","LN","NM","3.5","5.0","mmol/L","3.5-5.0"},
            {"2951-2","Sodium","LN","NM","136.0","145.0","mmol/L","136-145"},
            {"2028-9","CO2","LN","NM","22.0","29.0","mmol/L","22-29"},
            {"2075-0","Chloride","LN","NM","98.0","106.0","mmol/L","98-106"}
        });
    }

    private static final Map<String, String> RAD_REPORTS = Map.of(
        "71046^Chest X-Ray 2 Views^LN",
        "Frontal and lateral views of the chest are provided. The lungs are clear without focal " +
        "consolidation, pleural effusion, or pneumothorax. The cardiac silhouette is within normal limits. " +
        "The mediastinum is unremarkable. IMPRESSION: No acute cardiopulmonary abnormality."
    );

    private static final String[][] CPT_CODES = {
        {"99213","Office/Outpatient Visit Established"},
        {"99214","Office/Outpatient Visit Established Moderate"},
        {"99232","Subsequent Hospital Care"},
        {"99283","Emergency Department Visit Moderate"},
        {"36415","Venipuncture"},{"71046","Chest X-Ray 2 Views"}
    };

    public HL7MessageBuilder(String sendingApp, String sendingFacility,
                              String receivingApp, String receivingFacility, String hl7Version) {
        this.sendingApp      = sendingApp;
        this.sendingFacility = sendingFacility;
        this.receivingApp    = receivingApp;
        this.receivingFacility = receivingFacility;
        this.hl7Version      = hl7Version;
    }

    public String build(Patient patient, TimelineEvent event,
                        List<Person> nk1List, Person guarantor,
                        Map<String, Provider> team,
                        boolean inclPv2, boolean inclRol, List<String> rolRoles,
                        boolean inclNk1, boolean inclGt1) {
        String key = event.getMessageType() + "^" + event.getEventCode();
        return switch (key) {
            case "ADT^A01" -> adtA01(patient, event, nk1List, guarantor, team, inclPv2, inclRol, rolRoles, inclNk1, inclGt1);
            case "ADT^A02" -> adtA02(patient, event, nk1List, team, inclRol, rolRoles, inclNk1);
            case "ADT^A03" -> adtA03(patient, event, nk1List, team, inclRol, rolRoles, inclNk1);
            case "ADT^A04" -> adtA04(patient, event, nk1List, guarantor, team, inclPv2, inclRol, rolRoles, inclNk1, inclGt1);
            case "ADT^A08" -> adtA08(patient, event, nk1List, guarantor, team, inclRol, rolRoles, inclNk1, inclGt1);
            case "ORM^O01" -> ormO01(patient, event, team);
            case "ORU^R01" -> oruR01(patient, event, team);
            case "DFT^P03" -> dftP03(patient, event, guarantor, team, inclGt1);
            case "SIU^S12" -> siuS12(patient, event, team);
            default -> throw new IllegalArgumentException("No builder for " + key);
        };
    }

    // ── Segment builders ──────────────────────────────────────────────────────

    private String msh(String type, String code, LocalDateTime ts) {
        String id = String.format("LB%010d", msgCounter.getAndIncrement());
        return "MSH|^~\\&|" + sendingApp + "|" + sendingFacility + "|"
            + receivingApp + "|" + receivingFacility + "|"
            + fmt(ts) + "||" + type + "^" + code + "^" + type + "_" + code
            + "|" + id + "|P|" + hl7Version;
    }

    private String evn(String code, LocalDateTime ts) {
        return "EVN|" + code + "|" + fmt(ts) + "|||" + sendingApp + "|" + fmt(ts);
    }

    private String pid(Patient p) {
        return "PID|1||" + p.getMrn() + "^^^" + sendingFacility + "^MR"
            + "||" + p.hl7Name() + "||" + p.hl7Dob() + "|" + p.getSex()
            + "||" + p.getRaceCode() + "|" + p.hl7Address()
            + "||" + p.getPhoneHome() + "|" + nvl(p.getPhoneWork())
            + "|||" + p.getSsn() + "|" + p.getAccountNumber();
    }

    private String nk1(Person nk, int seq) {
        return "NK1|" + seq + "|" + nk.hl7Name()
            + "|" + nk.getRelationshipCode() + "^" + nk.relationshipDescription() + "^HL70063"
            + "|" + nk.hl7Address() + "|" + nk.getPhoneHome() + "|" + nvl(nk.getPhoneWork())
            + "|||||||||" + nk.getSex() + "|" + nk.hl7Dob();
    }

    private String gt1(Person g) {
        String num = "GTR" + (RNG.nextInt(9_000_000) + 1_000_000);
        return "GT1|1|" + num + "|" + g.hl7Name() + "|||" + g.hl7Address()
            + "|" + g.getPhoneHome() + "|" + nvl(g.getPhoneWork())
            + "|" + g.hl7Dob() + "|" + g.getSex() + "||" + g.getSsn()
            + "||||" + nvl(g.getEmployerName()) + "|" + nvl(g.getEmployerAddress())
            + "||" + g.getRelationshipCode() + "^" + g.relationshipDescription() + "^HL70063";
    }

    private String pv1(Patient p, TimelineEvent ev, Map<String,Provider> team,
                       LocalDateTime admitTime, LocalDateTime dischargeTime) {
        String loc   = ev.getMeta("location", "UNKNOWN");
        String cls   = ev.getMeta("patient_class", "I");
        Provider at  = team.getOrDefault("AT", p.getAttending());
        Provider rp  = team.get("RP");
        Provider cp  = team.get("CP");
        Provider ad  = team.getOrDefault("AD", at);
        return "PV1|1|" + cls + "|" + loc + "^^^" + sendingFacility + "^^^^^^^^^"
            + "||||" + at.hl7Xcn()
            + "|" + (rp != null ? rp.hl7Xcn() : "")
            + "|" + (cp != null ? cp.hl7Xcn() : "")
            + "||||" + ad.hl7Xcn()
            + "||||||" + p.getVisitNumber()
            + "||||||||||||||||||||||||"
            + (admitTime != null ? fmt(admitTime) : "") + "|"
            + (dischargeTime != null ? fmt(dischargeTime) : "");
    }

    private String pv2(Patient p, TimelineEvent ev) {
        String cls = ev.getMeta("patient_class", "I");
        LocalDateTime admitTime = ev.getMeta("admit_time", ev.getTimestamp());
        String reason, mode, los;
        if ("E".equals(cls)) {
            reason = "EMERG^Emergency Visit^LocalCodes";
            mode   = "A^Ambulance^HL70430";
            los    = "";
        } else if ("O".equals(cls)) {
            reason = "ROUT^Routine Office Visit^LocalCodes";
            mode   = "W^Walk-in^HL70430";
            los    = "";
        } else {
            reason = "ADMIT^Inpatient Admission^LocalCodes";
            mode   = "W^Walk-in^HL70430";
            int losDays = ev.getMeta("expected_los_days", 2);
            los    = String.valueOf(losDays);
        }
        String admitTs  = fmt(admitTime);
        String expDisch = (!"I".equals(cls) || los.isEmpty()) ? ""
            : fmt(admitTime.plusDays(Integer.parseInt(los)));
        return "PV2|||" + reason + "|||||" + admitTs + "|" + expDisch
            + "||" + "|" + los + "|" + ev.getMeta("location","Visit")
            + "||||||||||||||||||||||||" + mode;
    }

    private String rol(Provider prov, String roleCode, int seq, LocalDateTime ts) {
        String roleDesc = prov.roleDescription();
        String rolId    = String.format("ROL%04d%03d", seq, RNG.nextInt(1000));
        String phone    = nvl(prov.getPerson().getPhoneWork() != null
                            ? prov.getPerson().getPhoneWork()
                            : prov.getPerson().getPhoneHome());
        return "ROL|" + rolId + "|AD|" + roleCode + "^" + roleDesc + "^HL70443"
            + "|" + prov.hl7Xcn() + "|" + fmt(ts) + "||||||||" + phone;
    }

    private String in1(Patient p) {
        return "IN1|1|" + p.getInsuranceGroup() + "|" + p.getInsuranceName()
            + "||||||" + p.getInsuranceGroup() + "|" + p.getInsuranceId()
            + "||||||" + p.hl7Name() + "|SEL||||||||||||||||" + p.getInsuranceId();
    }

    // ── Message assemblers ────────────────────────────────────────────────────

    private String adtA04(Patient p, TimelineEvent ev, List<Person> nk1s, Person gt1,
                           Map<String,Provider> team, boolean pv2, boolean rol,
                           List<String> roles, boolean inclNk1, boolean inclGt1) {
        List<String> segs = new ArrayList<>(List.of(
            msh("ADT","A04",ev.getTimestamp()), evn("A04",ev.getTimestamp()), pid(p)));
        if (inclNk1) nk1s.forEach(nk -> segs.add(nk1(nk, nk1s.indexOf(nk)+1)));
        segs.add(pv1(p, ev, team, null, null));
        if (pv2) segs.add(pv2(p, ev));
        if (rol) addRol(segs, team, roles, ev.getTimestamp());
        if (inclGt1 && gt1 != null) segs.add(gt1(gt1));
        segs.add(in1(p));
        return join(segs);
    }

    private String adtA01(Patient p, TimelineEvent ev, List<Person> nk1s, Person gt1,
                           Map<String,Provider> team, boolean pv2, boolean rol,
                           List<String> roles, boolean inclNk1, boolean inclGt1) {
        LocalDateTime admitTime = ev.getMeta("admit_time", ev.getTimestamp());
        List<String> segs = new ArrayList<>(List.of(
            msh("ADT","A01",ev.getTimestamp()), evn("A01",ev.getTimestamp()), pid(p)));
        if (inclNk1) nk1s.forEach(nk -> segs.add(nk1(nk, nk1s.indexOf(nk)+1)));
        segs.add(pv1(p, ev, team, admitTime, null));
        if (pv2) segs.add(pv2(p, ev));
        if (rol) addRol(segs, team, roles, ev.getTimestamp());
        if (inclGt1 && gt1 != null) segs.add(gt1(gt1));
        segs.add(in1(p));
        return join(segs);
    }

    private String adtA02(Patient p, TimelineEvent ev, List<Person> nk1s,
                           Map<String,Provider> team, boolean rol,
                           List<String> roles, boolean inclNk1) {
        String toLoc   = ev.getMeta("to_location","UNKNOWN");
        Provider at    = team.getOrDefault("AT", p.getAttending());
        List<String> segs = new ArrayList<>(List.of(
            msh("ADT","A02",ev.getTimestamp()), evn("A02",ev.getTimestamp()), pid(p)));
        if (inclNk1) nk1s.forEach(nk -> segs.add(nk1(nk, nk1s.indexOf(nk)+1)));
        segs.add("PV1|1|I|" + toLoc + "^^^" + sendingFacility + "||||" + at.hl7Xcn()
            + "||||||||||||||" + p.getVisitNumber());
        if (rol) addRol(segs, team, roles, ev.getTimestamp());
        return join(segs);
    }

    private String adtA03(Patient p, TimelineEvent ev, List<Person> nk1s,
                           Map<String,Provider> team, boolean rol,
                           List<String> roles, boolean inclNk1) {
        LocalDateTime admitTime    = ev.getMeta("admit_time", ev.getTimestamp());
        LocalDateTime dischargeTime = ev.getMeta("discharge_time", ev.getTimestamp());
        List<String> segs = new ArrayList<>(List.of(
            msh("ADT","A03",ev.getTimestamp()), evn("A03",ev.getTimestamp()), pid(p)));
        if (inclNk1) nk1s.forEach(nk -> segs.add(nk1(nk, nk1s.indexOf(nk)+1)));
        segs.add(pv1(p, ev, team, admitTime, dischargeTime));
        if (rol) addRol(segs, team, roles, ev.getTimestamp());
        return join(segs);
    }

    private String adtA08(Patient p, TimelineEvent ev, List<Person> nk1s, Person gt1,
                           Map<String,Provider> team, boolean rol,
                           List<String> roles, boolean inclNk1, boolean inclGt1) {
        List<String> segs = new ArrayList<>(List.of(
            msh("ADT","A08",ev.getTimestamp()), evn("A08",ev.getTimestamp()), pid(p)));
        if (inclNk1) nk1s.forEach(nk -> segs.add(nk1(nk, nk1s.indexOf(nk)+1)));
        segs.add(pv1(p, ev, team, null, null));
        if (rol) addRol(segs, team, roles, ev.getTimestamp());
        if (inclGt1 && gt1 != null) segs.add(gt1(gt1));
        segs.add(in1(p));
        return join(segs);
    }

    private String ormO01(Patient p, TimelineEvent ev, Map<String,Provider> team) {
        LocalDateTime orderTime = ev.getMeta("order_time", ev.getTimestamp());
        String svcId    = ev.getMeta("universal_service_id","85025^Complete Blood Count^LN");
        String priority = ev.getMeta("priority","R");
        String ordNum   = "ORD" + (RNG.nextInt(90_000_000) + 10_000_000);
        Provider ord    = team.getOrDefault("OR", team.getOrDefault("AT", p.getAttending()));
        return join(List.of(
            msh("ORM","O01",ev.getTimestamp()), pid(p),
            pv1(p, ev, team, null, null),
            "ORC|NW|" + ordNum + "||||||||" + fmt(orderTime) + "|||" + ord.hl7Xcn(),
            "OBR|1|" + ordNum + "||" + svcId + "|" + priority + "|" + fmt(orderTime)
                + "|||||||||||" + ord.hl7Xcn()
        ));
    }

    private String oruR01(Patient p, TimelineEvent ev, Map<String,Provider> team) {
        LocalDateTime orderTime  = ev.getMeta("order_time", ev.getTimestamp());
        LocalDateTime resultTime = ev.getMeta("result_time", ev.getTimestamp());
        String resultStatus = ev.getMeta("result_status","F");
        String orderType    = ev.getMeta("order_type","LAB");
        String svcId        = ev.getMeta("universal_service_id","85025^Complete Blood Count^LN");
        String priority     = ev.getMeta("priority","R");
        String ordNum       = "ORD" + (RNG.nextInt(90_000_000) + 10_000_000);
        Provider ord        = team.getOrDefault("OR", team.getOrDefault("AT", p.getAttending()));
        Provider interp     = team.getOrDefault("PI", ord);

        List<String> segs = new ArrayList<>(List.of(
            msh("ORU","R01",ev.getTimestamp()), pid(p),
            pv1(p, ev, team, null, null),
            "OBR|1|" + ordNum + "||" + svcId + "|" + priority + "|" + fmt(orderTime)
                + "|" + fmt(resultTime) + "|" + fmt(resultTime)
                + "|||||||" + ord.hl7Xcn()
                + "|||" + fmt(resultTime) + "|||" + resultStatus
                + "|||||||||||||||" + interp.hl7Xcn()
        ));

        if ("RAD".equals(orderType)) {
            String report = RAD_REPORTS.getOrDefault(svcId,
                "Examination performed. No acute findings. Clinical correlation recommended.");
            segs.add("OBX|1|TX|" + svcId + "||" + report + "||||||" + resultStatus + "|||" + fmt(resultTime));
        } else {
            String[][] panel = LAB_PANELS.getOrDefault(svcId, LAB_PANELS.get("85025^Complete Blood Count^LN"));
            for (int i = 0; i < panel.length; i++) {
                String[] row = panel[i];
                double lo = Double.parseDouble(row[4]), hi = Double.parseDouble(row[5]);
                double val = lo + RNG.nextDouble() * (hi - lo);
                val = Math.round(val * 100.0) / 100.0;
                String flag = (val < lo) ? "L" : (val > hi) ? "H" : "N";
                segs.add("OBX|" + (i+1) + "|NM|" + row[0] + "^" + row[1] + "^" + row[2]
                    + "||" + val + "|" + row[6] + "|" + row[7] + "|" + flag
                    + "|||" + resultStatus + "|||" + fmt(resultTime));
            }
        }
        return join(segs);
    }

    private String dftP03(Patient p, TimelineEvent ev, Person gt1,
                           Map<String,Provider> team, boolean inclGt1) {
        String chgTs    = fmt(ev.getTimestamp());
        String[] cpt    = CPT_CODES[RNG.nextInt(CPT_CODES.length)];
        Provider at     = team.getOrDefault("AT", p.getAttending());
        List<String> segs = new ArrayList<>(List.of(
            msh("DFT","P03",ev.getTimestamp()), evn("P03",ev.getTimestamp()), pid(p),
            pv1(p, ev, team, null, null)));
        if (inclGt1 && gt1 != null) segs.add(gt1(gt1));
        segs.add("FT1|1|||" + chgTs + "|" + chgTs + "|CG|" + cpt[0] + "^" + cpt[1]
            + "^CPT|||1.0|||" + at.hl7Xcn());
        return join(segs);
    }

    private String siuS12(Patient p, TimelineEvent ev, Map<String,Provider> team) {
        int duration = ev.getMeta("duration_minutes",30);
        String apptId = "APT" + (RNG.nextInt(90_000_000) + 10_000_000);
        Provider at   = team.getOrDefault("AT", p.getAttending());
        return join(List.of(
            msh("SIU","S12",ev.getTimestamp()),
            "SCH|" + apptId + "||||||ROUTINE|" + duration + "|MIN|||" + at.hl7Xcn() + "||||" + fmt(ev.getTimestamp()),
            pid(p), pv1(p, ev, team, null, null)
        ));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void addRol(List<String> segs, Map<String,Provider> team,
                        List<String> roles, LocalDateTime ts) {
        int seq = 1;
        for (String role : roles) {
            if (team.containsKey(role)) {
                segs.add(rol(team.get(role), role, seq++, ts));
            }
        }
    }

    private static String join(List<String> segs) {
        return String.join("\r", segs) + "\r";
    }

    private static String fmt(LocalDateTime dt) {
        return dt != null ? dt.format(HL7_FMT) : "";
    }

    private static String nvl(String s) {
        return s != null ? s : "";
    }
}
