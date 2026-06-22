# Continuous Test Mode - User Guide

## Overview

Continuous Test Mode is a powerful new feature that enables **real-time HL7 message simulation**. Instead of generating all messages upfront and then sending them, continuous mode:

1. ✅ Generates scenarios continuously for a target duration
2. ✅ Sends each message at its precise timestamp in real-time
3. ✅ Simulates authentic healthcare workflows with proper message timing
4. ✅ Updates the UI live as scenarios are generated
5. ✅ Provides real-time statistics and monitoring

## What's New

### Features Added

**Core Engine**:
- `ContinuousTestRunner` - Orchestrates continuous generation and sending
- `MessageScheduler` - Handles real-time message delivery based on timestamps
- `ContinuousTestStats` - Tracks real-time statistics

**UI Enhancements**:
- "CONTINUOUS MODE" configuration panel
- Enable/disable checkbox
- Target duration spinner (1-1440 minutes)
- Live statistics display
- Stop button during execution
- Real-time progress tracking

**Configuration**:
- Continuous mode settings integrated into TestRunConfig
- Configurable target duration
- Reuses existing MLLP configuration

## How to Use Continuous Mode

### Step 1: Configure Your Test Scenarios

Set up your standard test configuration in the left panel:
- **Facility** details (name, ID, applications)
- **Provider Pool** size
- **Scenario Mix** (adjust sliders for different scenario types)
- **Segments** to include (PV2, ROL, NK1, GT1)
- **Date Range** (messages will be timestamped within this range)

### Step 2: Configure MLLP Connection

Scroll to the **"MLLP SENDER"** section:
- **MLLP Host**: `localhost` (or your HL7 server IP/hostname)
- **MLLP Port**: `2575` (or your server's port)

💡 **Required**: Continuous mode requires MLLP configuration since messages are sent immediately

### Step 3: Enable Continuous Mode

In the **"CONTINUOUS MODE"** section:
1. ✅ Check "Enable Continuous Mode"
2. Set **Target Duration** (in minutes)
   - Default: 60 minutes
   - Range: 1-1440 minutes (up to 24 hours)
3. The status field will show live statistics once started

### Step 4: Start Continuous Test

Click the **"▶ Generate"** button (it detects continuous mode automatically)

The system will:
1. Validate MLLP connection
2. Test connectivity to the server
3. Start continuous generation
4. Begin sending messages in real-time
5. Display a **"⏹ Stop Continuous Test"** button

### Step 5: Monitor Progress

During execution, you'll see:

**Live Statistics** (updated every second):
```
Generated: 45 scenarios | Sent: 127 | Queued: 8 | Failed: 0 | Rate: 12.3 msg/min
```

**Tree View**: Scenarios appear as they're generated (limited to last 100)

**Progress Bar**: Shows time elapsed vs. target duration

**Status Bar**: Current operation and timing information

### Step 6: Stop or Wait for Completion

**Option A - Let it complete**:
- Runs for the full target duration
- Automatic summary dialog when finished

**Option B - Stop early**:
- Click **"⏹ Stop Continuous Test"**
- Allows queued messages to finish sending
- Shows final statistics

## Real-Time Message Timing

### How It Works

Continuous mode simulates **authentic message flow** by respecting timestamp intervals:

```
Scenario: Inpatient Admission
├─ 09:00:00  ADT^A04 (Registration)     ← Sent immediately
├─ 09:15:00  ADT^A01 (Admit)            ← Waits 15 minutes
├─ 10:30:00  ORM^O01 (Lab Order)        ← Waits 1 hour 15 min
├─ 13:15:00  ORU^R01 (Lab Results)      ← Waits 2 hours 45 min
├─ 2 days later...
└─ 11:00:00  ADT^A03 (Discharge)        ← Waits 2 days
```

**Time Offset**: Since configured date ranges may be historical, the system automatically offsets timestamps to the present while preserving intervals.

**Example**:
- Your date range: January 1-31, 2024 (historical)
- Scenario generated: January 5, 2024 @ 09:00
- **Actual send time**: Today @ current time + intervals
- Messages maintain proper spacing (15 min, 1hr 15min, etc.)

## Performance & Limits

### Memory Management

- **Scenario Limit**: Keeps last 500 scenarios in memory
- **Display Limit**: Shows last 100 scenarios in tree view
- Older scenarios automatically removed (ring buffer)
- Prevents UI slowdown during long runs

### Generation Rate

- Typical: **5-15 scenarios/minute**
- Depends on scenario complexity and MLLP server response time
- Each scenario generates 2-6 messages on average
- Total: **10-60 messages/minute** typical throughput

### Network Considerations

- Messages sent via TCP/IP (MLLP protocol)
- Each message waits for ACK before completing
- Network latency affects overall throughput
- Failed sends tracked in statistics

## Error Handling

### Connection Failures

If MLLP server is unreachable:
- **Before start**: Shows error dialog, doesn't begin
- **During execution**: Tracks failed messages, continues generating

### Message Send Failures

- Individual message failures logged
- Statistics show failed count
- Generation continues (doesn't stop on errors)
- Review errors after completion

### Graceful Shutdown

When stopping:
1. Immediately stops generating new scenarios
2. Allows queued messages to complete sending
3. Waits up to 30 seconds for pending sends
4. Forces shutdown if timeout exceeded
5. Displays final statistics

## Example Use Cases

### 1. Load Testing an Interface Engine

```
Target Duration: 120 minutes (2 hours)
Scenario Mix: 50% Inpatient, 30% Outpatient, 20% Emergency
Result: ~1200 scenarios, ~4000 messages over 2 hours
```

### 2. Workflow Validation

```
Target Duration: 30 minutes
Scenario Mix: 100% Inpatient Admission
Result: Tests complete admit-to-discharge workflows
```

### 3. Integration Testing

```
Target Duration: 480 minutes (8 hours)
Scenario Mix: Realistic mix (35% IP, 30% OP, etc.)
Result: Simulates full business day of messages
```

### 4. Stress Testing

```
Target Duration: 1440 minutes (24 hours)
Provider Count: 100
Scenario Mix: High volume mix
Result: Continuous 24-hour load test
```

## Statistics Explained

### Scenarios Generated
Number of complete clinical scenarios created (e.g., patient admissions, lab orders)

### Messages Sent
Successfully transmitted messages with ACK received

### Messages Queued
Messages scheduled but not yet sent (waiting for their timestamp)

### Messages Failed
Send attempts that encountered errors (network, server rejection, timeout)

### Rate (msg/min)
Average messages per minute since start

**Formula**: `(total sent) / (elapsed minutes)`

## Comparison: Continuous vs. Batch Mode

| Feature | Batch Mode | Continuous Mode |
|---------|-----------|-----------------|
| **Generation** | All upfront | Continuous over time |
| **Sending** | Manual or batch after generation | Real-time as generated |
| **Timing** | No message spacing | Real timestamp intervals |
| **Duration** | Fixed count | Time-based target |
| **Use Case** | Export files, one-time sends | Live testing, load testing |
| **Memory** | All scenarios kept | Ring buffer (500 limit) |
| **MLLP** | Optional | Required |

## Advanced Configuration

### Scenario Mix Strategy

For realistic continuous testing, use authentic mix percentages:

```
Inpatient Admission:  35%
Outpatient Visit:     30%
Emergency Admission:  15%
Lab Order:            10%
Radiology Order:       5%
Patient Transfer:      3%
Patient Update:        1%
Scheduled Appointment: 1%
```

### Target Duration Selection

**Short Tests (1-30 minutes)**:
- Quick validation
- Integration smoke tests
- Demo/training

**Medium Tests (30-240 minutes)**:
- Workflow validation
- Moderate load testing
- Shift simulation

**Long Tests (4-24 hours)**:
- Full business day simulation
- Stress testing
- Endurance testing

### Provider Pool Sizing

- **Small (10-20)**: Focused testing, specific providers
- **Medium (20-50)**: Realistic hospital unit
- **Large (50-100+)**: Enterprise-scale facility

More providers = more realistic distribution, less repeated assignments

## Troubleshooting

### "MLLP Configuration Required" Error

**Cause**: Host or port not configured

**Solution**:
1. Scroll to "MLLP SENDER" section
2. Enter host (e.g., `localhost`)
3. Enter port (e.g., `2575`)
4. Click Generate again

### "Cannot connect to MLLP server" Error

**Cause**: Server not running or unreachable

**Solution**:
1. Verify MLLP server is running
2. Test with: `telnet localhost 2575`
3. Check firewall settings
4. Try Python test server: `python3 test_mllp_server.py 2575`

### Messages Queueing But Not Sending

**Cause**: MLLP server not responding

**Check**:
1. Server logs for errors
2. Network connectivity
3. Server capacity/performance

### High Failure Rate

**Possible Causes**:
- Server rejecting messages (validation errors)
- Network instability
- Server overload

**Solutions**:
- Review server logs for rejection reasons
- Reduce generation rate (smaller scenario mix)
- Check network quality

### UI Becoming Slow

**Cause**: Too many scenarios in tree view

**Automatic Mitigation**:
- Tree view limited to 100 scenarios
- Older scenarios automatically removed
- Memory limit of 500 scenarios

**Manual Solution**:
- Click "✕ Clear" to reset
- Restart continuous mode with shorter duration

## Tips & Best Practices

### ✅ DO

- Start with short durations (5-10 minutes) for initial testing
- Monitor statistics during first run
- Have MLLP test server ready before starting
- Use realistic scenario mixes for authentic testing
- Review final statistics after completion

### ❌ DON'T

- Start 24-hour test without validating setup first
- Run continuous mode without MLLP server running
- Expect exact message counts (they vary based on timing)
- Leave UI unattended for very long runs (monitor periodically)
- Forget to stop before closing application

## Files Added/Modified

### New Files

```
src/main/java/com/localbridge/hl7gen/
├── engine/
│   ├── ContinuousTestRunner.java    (orchestrator)
│   └── MessageScheduler.java         (real-time scheduling)
└── model/
    └── ContinuousTestStats.java      (statistics tracking)
```

### Modified Files

```
src/main/java/com/localbridge/hl7gen/
├── engine/
│   └── TestRun.java                  (+generateSingleScenario method)
├── model/
│   └── TestRunConfig.java            (+continuous mode config)
├── App.java                          (+continuous mode UI)
└── module-info.java                  (+exports sender package)
```

## Future Enhancements

Potential additions for future releases:

- [ ] Configurable time acceleration (run at 10x speed)
- [ ] Pause/resume functionality
- [ ] Export during continuous mode (append to file)
- [ ] Multiple MLLP destinations simultaneously
- [ ] Scheduled start time (begin at specific time)
- [ ] Business hours only mode (9 AM - 5 PM)
- [ ] Weekend/holiday simulation
- [ ] Custom scenario patterns
- [ ] Message replay from file

## Support

For issues or questions:

1. Review this guide thoroughly
2. Check MLLP_SENDER_GUIDE.md for MLLP-specific help
3. Test with included `test_mllp_server.py`
4. Use network diagnostic tools (tcpdump, netcat)

---

**Version**: 1.0
**Feature Status**: ✅ Complete and Ready for Use
**Last Updated**: June 2026
