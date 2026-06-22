# MLLP Sender Architecture

## Component Overview

```
┌─────────────────────────────────────────────────────────────────────┐
│                         HL7 Test Generator                          │
│                                                                     │
│  ┌──────────────┐   ┌──────────────┐   ┌────────────────────┐    │
│  │   UI Layer   │   │    Engine    │   │    Generator       │    │
│  │  (App.java)  │──▶│  (TestRun)   │──▶│ (HL7MessageBuilder)│    │
│  └──────────────┘   └──────────────┘   └────────────────────┘    │
│         │                                          │               │
│         │ User clicks                              │               │
│         │ "Send via MLLP"                         │               │
│         ▼                                          ▼               │
│  ┌──────────────────────────────────────────────────────────┐    │
│  │              sendViaMLLP() Method                         │    │
│  │  • Validates host/port configuration                      │    │
│  │  • Collects all generated messages                        │    │
│  │  • Shows confirmation dialog                              │    │
│  │  • Creates background Task                                │    │
│  └──────────────────────────────────────────────────────────┘    │
│         │                                                          │
│         ▼                                                          │
│  ┌──────────────────────────────────────────────────────────┐    │
│  │              MLLPSender Class                             │    │
│  │         (sender/MLLPSender.java)                          │    │
│  │                                                            │    │
│  │  • testConnection()    - Verify server availability       │    │
│  │  • sendMessage()       - Transmit single message          │    │
│  │  • readMLLPMessage()   - Read ACK response                │    │
│  └──────────────────────────────────────────────────────────┘    │
│         │                                                          │
└─────────┼──────────────────────────────────────────────────────────┘
          │
          │ TCP/IP Socket
          │ (MLLP Protocol)
          ▼
┌─────────────────────────────────────────────────────────────────────┐
│                         Network Layer                               │
│                                                                     │
│         ┌────────────────────────────────────┐                     │
│         │      MLLP Message Format           │                     │
│         │                                    │                     │
│         │  <VT>                              │  0x0B (Start Block) │
│         │  MSH|^~\&|SENDING|FACILITY|...    │  Message Content    │
│         │  PID|1||12345^^^MR||...           │                     │
│         │  PV1|1|I|Ward 3W||...             │                     │
│         │  <FS>                              │  0x1C (End Block)   │
│         │  <CR>                              │  0x0D (Terminator)  │
│         └────────────────────────────────────┘                     │
│                          │                                          │
└──────────────────────────┼──────────────────────────────────────────┘
                           │
                           │ TCP Connection
                           │ (Host:Port)
                           ▼
┌─────────────────────────────────────────────────────────────────────┐
│                      HL7 MLLP Server                                │
│                  (Interface Engine / Test Server)                   │
│                                                                     │
│  Examples:                                                          │
│  • HAPI Test Panel (localhost:2575)                                │
│  • Mirth Connect Interface Engine                                  │
│  • Rhapsody Integration Engine                                     │
│  • InterSystems HealthShare                                        │
│  • Custom HL7 Application                                          │
│                                                                     │
│  ┌──────────────────────────────────────────────────────────┐     │
│  │                Server Processing                          │     │
│  │  1. Accept TCP connection                                 │     │
│  │  2. Read MLLP-framed message                              │     │
│  │  3. Parse HL7 message                                     │     │
│  │  4. Validate message structure                            │     │
│  │  5. Process/route message                                 │     │
│  │  6. Generate ACK (acknowledgment)                         │     │
│  │  7. Send ACK back with MLLP framing                       │     │
│  └──────────────────────────────────────────────────────────┘     │
│                           │                                         │
└───────────────────────────┼─────────────────────────────────────────┘
                            │
                            │ ACK Response
                            ▼
                   ┌────────────────────┐
                   │   <VT>             │
                   │   MSH|^~\&|...     │
                   │   MSA|AA|...       │
                   │   <FS><CR>         │
                   └────────────────────┘
```

## Sequence Diagram: Sending a Single Message

```
User              App.java          MLLPSender         HL7 Server
 │                   │                   │                  │
 │  Click "Send"     │                   │                  │
 ├──────────────────▶│                   │                  │
 │                   │                   │                  │
 │                   │ Validate Config   │                  │
 │                   ├──────────┐        │                  │
 │                   │          │        │                  │
 │                   │◀─────────┘        │                  │
 │                   │                   │                  │
 │  Confirm Dialog   │                   │                  │
 │◀──────────────────┤                   │                  │
 │                   │                   │                  │
 │  Click OK         │                   │                  │
 ├──────────────────▶│                   │                  │
 │                   │                   │                  │
 │                   │ testConnection()  │                  │
 │                   ├──────────────────▶│                  │
 │                   │                   │  TCP Connect     │
 │                   │                   ├─────────────────▶│
 │                   │                   │                  │
 │                   │                   │  Connected       │
 │                   │                   │◀─────────────────┤
 │                   │   true            │                  │
 │                   │◀──────────────────┤                  │
 │                   │                   │                  │
 │                   │ sendMessage(msg1) │                  │
 │                   ├──────────────────▶│                  │
 │                   │                   │  <VT>MSG<FS><CR> │
 │                   │                   ├─────────────────▶│
 │                   │                   │                  │
 │                   │                   │                  ├─┐ Process
 │                   │                   │                  │ │ Validate
 │                   │                   │                  │ │ Route
 │                   │                   │                  │◀┘
 │                   │                   │                  │
 │                   │                   │  <VT>ACK<FS><CR> │
 │                   │                   │◀─────────────────┤
 │                   │   "ACK|AA|..."    │                  │
 │                   │◀──────────────────┤                  │
 │                   │                   │                  │
 │  Update Progress  │                   │                  │
 │◀──────────────────┤                   │                  │
 │  "Sent 1/10"      │                   │                  │
 │                   │                   │                  │
 │       ... (repeat for remaining messages) ...            │
 │                   │                   │                  │
 │  Success Dialog   │                   │                  │
 │◀──────────────────┤                   │                  │
 │  "Sent 10 msgs"   │                   │                  │
```

## Data Flow

### Input (HL7 Message)
```
MSH|^~\&|LOCALBRIDGE|TESTMED|TEST_SYSTEM|TEST_FACILITY|20260621204500||ADT^A01|LB0000000001|P|2.5.1
EVN|A01|20260621204500|||LOCALBRIDGE|20260621204500
PID|1||PT123456^^^TESTMED^MR||DOE^JOHN^M||19800515|M||2106-3|123 MAIN ST^^BIRMINGHAM^AL^35203^USA||205-555-1234|205-555-5678|||123-45-6789|ACC789012
PV1|1|I|MED-SURG 3W^^^TESTMED^^^^^^^^^||||1234567890^SMITH^JANE^A^^MD^NPI||||||||||||V123456789
```

### MLLP Wrapping
```
Byte Stream:
0x0B                                    (Start Block - VT)
MSH|^~\&|LOCALBRIDGE|TESTMED|...       (Message Content)
0x1C                                    (End Block - FS)
0x0D                                    (Carriage Return)
```

### Output (ACK Response)
```
MSH|^~\&|TEST_SYSTEM|TEST_FACILITY|LOCALBRIDGE|TESTMED|20260621204501||ACK^A01|ACK0001|P|2.5.1
MSA|AA|LB0000000001|Message Accepted
```

## Class Structure

```
com.localbridge.hl7gen.sender/
│
└── MLLPSender.java
    │
    ├── Fields
    │   ├── START_BLOCK: byte = 0x0B
    │   ├── END_BLOCK: byte = 0x1C
    │   ├── CARRIAGE_RETURN: byte = 0x0D
    │   ├── host: String
    │   ├── port: int
    │   └── timeout: int
    │
    ├── Constructors
    │   ├── MLLPSender(host, port)
    │   └── MLLPSender(host, port, timeout)
    │
    ├── Public Methods
    │   ├── sendMessage(String): String
    │   │   └── Sends single message, returns ACK
    │   │
    │   ├── sendMessages(List<String>): List<String>
    │   │   └── Sends multiple messages on single connection
    │   │
    │   ├── sendMessagesIndividually(List<String>): SendResult
    │   │   └── Sends each message on separate connection
    │   │
    │   └── testConnection(): boolean
    │       └── Tests if server is reachable
    │
    ├── Private Methods
    │   └── readMLLPMessage(InputStream): String
    │       └── Reads MLLP-framed response
    │
    └── Inner Classes
        └── SendResult
            ├── successCount: int
            ├── totalCount: int
            ├── errors: List<String>
            └── getSummary(): String
```

## Error Handling Flow

```
┌─────────────────────────────────────────────────────────────┐
│                  Error Handling Strategy                    │
└─────────────────────────────────────────────────────────────┘

1. Configuration Validation
   ├─ Empty host/port ──▶ Show warning dialog
   ├─ Invalid port ─────▶ Show error dialog
   └─ No messages ──────▶ Show warning dialog

2. Connection Testing
   ├─ Cannot connect ───▶ Throw RuntimeException
   ├─ Timeout ──────────▶ IOException caught, error dialog
   └─ Host unreachable ─▶ IOException caught, error dialog

3. Message Transmission
   ├─ Send error ───────▶ Log error, continue to next message
   ├─ Read timeout ─────▶ Log error, continue to next message
   └─ Socket closed ────▶ Reconnect attempt, then fail

4. Result Reporting
   ├─ Full success ─────▶ Green success dialog
   ├─ Partial success ──▶ Yellow warning dialog with errors
   └─ Complete failure ─▶ Red error dialog
```

## Thread Model

```
Main JavaFX Thread
├─ UI Rendering
├─ Event Handling
└─ Button Click Handler
    │
    └─ Spawns ──▶ Background Task Thread
                  │
                  ├─ Progress Updates (Platform.runLater)
                  │  └─ Update progress bar
                  │
                  ├─ Message Updates (Platform.runLater)
                  │  └─ Update status label
                  │
                  ├─ MLLP Transmission (Blocking I/O)
                  │  ├─ Socket.connect()
                  │  ├─ OutputStream.write()
                  │  └─ InputStream.read()
                  │
                  └─ On Complete (Platform.runLater)
                     └─ Show result dialog
```

## Network Protocol

```
TCP/IP Stack:
┌──────────────────────────────────────┐
│  Application Layer: MLLP             │
│  ┌────────────────────────────────┐  │
│  │ Start Block (0x0B)             │  │
│  │ HL7 Message (Pipe-delimited)   │  │
│  │ End Block (0x1C)               │  │
│  │ Carriage Return (0x0D)         │  │
│  └────────────────────────────────┘  │
├──────────────────────────────────────┤
│  Transport Layer: TCP                │
│  • Connection-oriented               │
│  • Reliable, ordered delivery        │
│  • Flow control                      │
│  • Port: Configurable (default 2575) │
├──────────────────────────────────────┤
│  Network Layer: IP                   │
│  • IPv4/IPv6 addressing              │
│  • Routing                           │
├──────────────────────────────────────┤
│  Link Layer: Ethernet/WiFi           │
└──────────────────────────────────────┘
```

## Configuration Parameters

| Parameter | Location | Default | Modifiable |
|-----------|----------|---------|------------|
| Host | UI Config Panel | `localhost` | ✅ Runtime |
| Port | UI Config Panel | `2575` | ✅ Runtime |
| Timeout | MLLPSender.java:659 | `10000ms` | ⚙️ Code only |
| Start Block | MLLPSender.java:20 | `0x0B` | ⚙️ Code only |
| End Block | MLLPSender.java:21 | `0x1C` | ⚙️ Code only |
| Terminator | MLLPSender.java:22 | `0x0D` | ⚙️ Code only |
| Encoding | MLLPSender.java:55 | `UTF-8` | ⚙️ Code only |

## Integration Points

```
External Systems:
┌────────────────────────────────────────────────────────────┐
│                                                            │
│  HL7 Generator ──MLLP──▶ HL7 Interface Engine             │
│                            │                               │
│                            ├──▶ EMR System (Epic, Cerner)  │
│                            ├──▶ Lab System (Sunquest)      │
│                            ├──▶ PACS (Radiology)           │
│                            ├──▶ Pharmacy System            │
│                            └──▶ Billing System             │
│                                                            │
└────────────────────────────────────────────────────────────┘
```

## Performance Characteristics

| Metric | Value | Notes |
|--------|-------|-------|
| Latency per message | 5-50ms | Depends on network & server |
| Throughput | 100-200 msg/s | Single-threaded |
| Memory per message | 1-2 KB | Held in memory during send |
| Connection overhead | ~10ms | Per new connection |
| Max batch size | Unlimited | Limited by memory only |
| Concurrent connections | 1 | Sequential sending only |

---

**Document Version**: 1.0
**Last Updated**: June 2026
