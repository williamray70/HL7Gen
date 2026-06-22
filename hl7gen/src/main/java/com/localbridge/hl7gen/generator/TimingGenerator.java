package com.localbridge.hl7gen.generator;

import com.localbridge.hl7gen.model.*;
import java.time.LocalDateTime;
import java.util.*;

public class TimingGenerator {

    private final Random rng;
    private final LocalDateTime baseTime;

    public TimingGenerator(LocalDateTime baseTime) {
        this.rng      = new Random();
        this.baseTime = (baseTime != null) ? baseTime : defaultBaseTime();
    }

    private LocalDateTime defaultBaseTime() {
        return LocalDateTime.now()
               .withHour(6 + new Random().nextInt(14))
               .withMinute(new Random().nextInt(60))
               .withSecond(new Random().nextInt(60))
               .withNano(0);
    }

    public List<TimelineEvent> generate(ScenarioType type) {
        return switch (type) {
            case INPATIENT_ADMISSION   -> inpatientAdmission();
            case OUTPATIENT_VISIT      -> outpatientVisit();
            case EMERGENCY_ADMISSION   -> emergencyAdmission();
            case LAB_ORDER             -> labOrder();
            case RADIOLOGY_ORDER       -> radiologyOrder();
            case PATIENT_TRANSFER      -> patientTransfer();
            case PATIENT_UPDATE        -> patientUpdate();
            case SCHEDULED_APPOINTMENT -> scheduledAppointment();
        };
    }

    private LocalDateTime advance(LocalDateTime from, int minMin, int maxMin) {
        return from.plusMinutes(minMin + rng.nextInt(maxMin - minMin + 1));
    }

    private LocalDateTime advanceDays(LocalDateTime from, int minDays, int maxDays) {
        int days = minDays + rng.nextInt(maxDays - minDays + 1);
        return from.plusDays(days).plusHours(rng.nextInt(10));
    }

    private List<TimelineEvent> inpatientAdmission() {
        List<TimelineEvent> events = new ArrayList<>();
        LocalDateTime t = baseTime;

        events.add(new TimelineEvent("Patient Registration", "ADT", "A04", t)
            .withMeta("location", "Admissions Desk").withMeta("patient_class", "I"));

        t = advance(t, 15, 45);
        LocalDateTime admitTime = t;
        events.add(new TimelineEvent("Inpatient Admit", "ADT", "A01", t)
            .withMeta("location", "Medical/Surgical 3W")
            .withMeta("patient_class", "I")
            .withMeta("admit_time", t));

        t = advance(t, 60, 240);
        LocalDateTime orderTime = t;
        events.add(new TimelineEvent("Lab Order — CBC", "ORM", "O01", t)
            .withMeta("order_type", "LAB").withMeta("priority", "R")
            .withMeta("order_time", t)
            .withMeta("universal_service_id", "85025^Complete Blood Count^LN"));

        t = advance(t, 120, 360);
        events.add(new TimelineEvent("Lab Results — CBC", "ORU", "R01", t)
            .withMeta("order_type", "LAB").withMeta("order_time", orderTime)
            .withMeta("result_time", t).withMeta("result_status", "F")
            .withMeta("universal_service_id", "85025^Complete Blood Count^LN"));

        t = advanceDays(admitTime, 1, 4);
        LocalDateTime dischargeTime = t;
        events.add(new TimelineEvent("Patient Discharge", "ADT", "A03", t)
            .withMeta("location", "Medical/Surgical 3W")
            .withMeta("patient_class", "I")
            .withMeta("admit_time", admitTime)
            .withMeta("discharge_time", t)
            .withMeta("discharge_disposition", "01")
            .withMeta("expected_los_days", 3));

        t = advance(t, 30, 90);
        events.add(new TimelineEvent("Charge Posting", "DFT", "P03", t)
            .withMeta("charge_time", t));

        return events;
    }

    private List<TimelineEvent> outpatientVisit() {
        List<TimelineEvent> events = new ArrayList<>();
        LocalDateTime t = baseTime;

        events.add(new TimelineEvent("Patient Registration", "ADT", "A04", t)
            .withMeta("location", "Outpatient Clinic").withMeta("patient_class", "O"));

        t = advance(t, 5, 20);
        LocalDateTime admitTime = t;
        events.add(new TimelineEvent("Outpatient Check-In", "ADT", "A01", t)
            .withMeta("location", "Exam Room 4")
            .withMeta("patient_class", "O").withMeta("admit_time", t));

        t = advance(t, 30, 180);
        events.add(new TimelineEvent("Outpatient Discharge", "ADT", "A03", t)
            .withMeta("location", "Outpatient Clinic")
            .withMeta("patient_class", "O")
            .withMeta("admit_time", admitTime)
            .withMeta("discharge_time", t).withMeta("discharge_disposition", "01"));

        return events;
    }

    private List<TimelineEvent> emergencyAdmission() {
        List<TimelineEvent> events = new ArrayList<>();
        LocalDateTime t = baseTime;

        events.add(new TimelineEvent("ED Registration", "ADT", "A04", t)
            .withMeta("location", "Emergency Department").withMeta("patient_class", "E"));

        t = advance(t, 2, 10);
        LocalDateTime admitTime = t;
        events.add(new TimelineEvent("ED Admit", "ADT", "A01", t)
            .withMeta("location", "Emergency Department Bay 3")
            .withMeta("patient_class", "E").withMeta("admit_time", t));

        t = advance(t, 3, 15);
        LocalDateTime orderTime = t;
        events.add(new TimelineEvent("STAT Lab Order — BMP", "ORM", "O01", t)
            .withMeta("order_type", "LAB").withMeta("priority", "S")
            .withMeta("order_time", t)
            .withMeta("universal_service_id", "24323-8^Basic Metabolic Panel^LN"));

        t = advance(t, 30, 90);
        events.add(new TimelineEvent("STAT Lab Results — BMP", "ORU", "R01", t)
            .withMeta("order_type", "LAB").withMeta("order_time", orderTime)
            .withMeta("result_time", t).withMeta("result_status", "F").withMeta("priority", "S")
            .withMeta("universal_service_id", "24323-8^Basic Metabolic Panel^LN"));

        t = advance(t, 120, 480);
        events.add(new TimelineEvent("ED Discharge", "ADT", "A03", t)
            .withMeta("location", "Emergency Department")
            .withMeta("patient_class", "E")
            .withMeta("admit_time", admitTime)
            .withMeta("discharge_time", t).withMeta("discharge_disposition", "01"));

        return events;
    }

    private List<TimelineEvent> labOrder() {
        LocalDateTime orderTime = baseTime;
        return List.of(
            new TimelineEvent("Lab Order", "ORM", "O01", orderTime)
                .withMeta("order_type","LAB").withMeta("priority","R")
                .withMeta("order_time", orderTime)
                .withMeta("universal_service_id","85025^Complete Blood Count^LN"),
            new TimelineEvent("Lab Results", "ORU", "R01", advance(orderTime,120,480))
                .withMeta("order_type","LAB").withMeta("order_time", orderTime)
                .withMeta("result_time", advance(orderTime,120,480))
                .withMeta("result_status","F")
                .withMeta("universal_service_id","85025^Complete Blood Count^LN")
        );
    }

    private List<TimelineEvent> radiologyOrder() {
        LocalDateTime orderTime = baseTime;
        LocalDateTime prelim    = advance(orderTime, 60, 120);
        LocalDateTime finalTs   = advance(prelim, 30, 120);
        return List.of(
            new TimelineEvent("Radiology Order — Chest X-Ray","ORM","O01",orderTime)
                .withMeta("order_type","RAD").withMeta("priority","R")
                .withMeta("order_time",orderTime)
                .withMeta("universal_service_id","71046^Chest X-Ray 2 Views^LN"),
            new TimelineEvent("Radiology Preliminary Report","ORU","R01",prelim)
                .withMeta("order_type","RAD").withMeta("order_time",orderTime)
                .withMeta("result_time",prelim).withMeta("result_status","P")
                .withMeta("universal_service_id","71046^Chest X-Ray 2 Views^LN"),
            new TimelineEvent("Radiology Final Report","ORU","R01",finalTs)
                .withMeta("order_type","RAD").withMeta("order_time",orderTime)
                .withMeta("result_time",finalTs).withMeta("result_status","F")
                .withMeta("universal_service_id","71046^Chest X-Ray 2 Views^LN")
        );
    }

    private List<TimelineEvent> patientTransfer() {
        LocalDateTime admitTime    = baseTime;
        LocalDateTime transferTime = advance(admitTime, 120, 1440);
        return List.of(
            new TimelineEvent("Inpatient Admit","ADT","A01",admitTime)
                .withMeta("location","Medical/Surgical 3W")
                .withMeta("patient_class","I").withMeta("admit_time",admitTime),
            new TimelineEvent("Unit Transfer","ADT","A02",transferTime)
                .withMeta("from_location","Medical/Surgical 3W")
                .withMeta("to_location","ICU 2N").withMeta("patient_class","I")
        );
    }

    private List<TimelineEvent> patientUpdate() {
        return List.of(new TimelineEvent("Patient Demographics Update","ADT","A08",baseTime)
            .withMeta("location","Admissions").withMeta("patient_class","I"));
    }

    private List<TimelineEvent> scheduledAppointment() {
        int duration = new int[]{15,30,45,60}[rng.nextInt(4)];
        return List.of(new TimelineEvent("Appointment Scheduled","SIU","S12",baseTime)
            .withMeta("appointment_type","ROUTINE").withMeta("duration_minutes",duration));
    }
}
