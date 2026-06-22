# Quick Test: Continuous Mode (5 Minutes)

## Prerequisites

- HL7 Generator built successfully
- Python 3 installed (for test server)

## Step-by-Step Test

### Terminal 1: Start MLLP Test Server

```bash
cd /home/amanda/HL7/hl7gen
python3 test_mllp_server.py 2575
```

**Expected Output**:
```
======================================================================
MLLP Test Server Started
Listening on 0.0.0.0:2575
Time: 2026-06-21 21:20:00
======================================================================

Waiting for connections...
```

### Terminal 2: Run HL7 Generator

```bash
cd /home/amanda/HL7/hl7gen
./run.sh
```

**Expected**: JavaFX GUI opens

## Configure & Test

### 1. Basic Configuration (Optional - defaults are fine)

Leave defaults or adjust:
- Facility settings
- Provider count: 20
- Scenario mix sliders

### 2. Configure MLLP

Scroll to **"MLLP SENDER"** section:
- ✅ Host: `localhost`  (already default)
- ✅ Port: `2575` (already default)

### 3. Enable Continuous Mode

Scroll to **"CONTINUOUS MODE"** section:
- ✅ Check "Enable Continuous Mode"
- Set Target Duration: `5` minutes (for quick test)

### 4. Start Test

Click **"▶ Generate"** button

**What Happens**:
1. Connection test to localhost:2575 ✅
2. Continuous mode starts
3. "⏹ Stop Continuous Test" button appears
4. Scenarios begin generating

### 5. Watch the Magic! ✨

**In Terminal 1 (MLLP Server)**:
```
======================================================================
New connection from 127.0.0.1:XXXXX
======================================================================

📨 Message #1 received at 21:21:15
----------------------------------------------------------------------
  MSH: Type=ADT^A04, ID=LB0000000001
  PID: ID=pt_000000^^^TESTMED^MR, Name=DOE^JOHN^M
  PV1: Class=I, Location=MED-SURG 3W^^^TESTMED
----------------------------------------------------------------------
✅ ACK sent

📨 Message #2 received at 21:21:30
... (more messages)
```

**In GUI**:
- Tree view populates with scenarios
- Status updates: `Generated: 3 scenarios | Sent: 8 | Queued: 2 | Failed: 0 | Rate: 10.5 msg/min`
- Progress bar shows time remaining

### 6. Stop (Optional)

Either:
- **Wait** for 5 minutes to complete automatically
- **Click** "⏹ Stop Continuous Test" to stop early

### 7. Review Results

After completion:
- ✅ Final statistics dialog
- ✅ All scenarios in tree view
- ✅ Messages visible in MLLP server terminal

## Expected Results

**After 5 Minutes**:
- ~25-50 scenarios generated
- ~75-200 messages sent
- All ACKs received (0 failures)
- Tree view shows scenarios
- Provider pool table populated

## Verify Real-Time Timing

1. Click on a scenario in the tree
2. Expand to see messages
3. Note timestamps in square brackets `[20260621212115]`
4. Click different messages
5. View formatted message in bottom panel

**Check Message Spacing**:
- ADT^A04 (Registration)
- ADT^A01 (Admit) - ~15-45 min later
- ORM^O01 (Lab Order) - ~1-4 hours after admit
- ORU^R01 (Results) - ~2-6 hours after order

Messages are spaced according to realistic clinical workflows!

## Troubleshooting Quick Test

### Error: "Cannot connect to localhost:2575"

**Fix**: Make sure test server is running in Terminal 1

```bash
# Check if server is running
netstat -an | grep 2575

# Should show:
tcp  0  0 0.0.0.0:2575  0.0.0.0:*  LISTEN
```

### No Messages Appearing

**Check**:
1. Terminal 1 shows "New connection" message
2. GUI status shows "Sent: X" increasing
3. Look for errors in Terminal 1

### Messages Queueing But Not Sending

**Normal**: Messages wait for their timestamp! Check "Queued" count - it will go down as messages send.

## Success Criteria

✅ MLLP server receives messages
✅ ACKs sent back successfully
✅ Scenarios appear in tree view
✅ Statistics update in real-time
✅ No failed messages
✅ Test completes or stops gracefully

## Next Steps

After successful 5-minute test:

1. **Try longer duration**: 30-60 minutes
2. **Adjust scenario mix**: 100% Inpatient Admissions
3. **Increase providers**: 50-100 providers
4. **Monitor performance**: Watch messages/minute rate

## Production Testing

For real HL7 server testing:

1. Get server IP/hostname and port
2. Update MLLP configuration
3. Test connection first (30 seconds)
4. Start with short duration (10-15 min)
5. Monitor server logs
6. Gradually increase duration

---

**Quick Test Time**: 5 minutes
**Confidence Level**: High - validates entire feature
