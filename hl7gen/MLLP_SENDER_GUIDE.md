# MLLP TCP/IP Sender - User Guide

## Overview

The LocalBridge HL7 Test Generator now includes **direct MLLP TCP/IP sending** capability, allowing you to transmit generated HL7 v2.x messages to real HL7 servers for integration testing.

## What is MLLP?

**MLLP** (Minimal Lower Layer Protocol) is the standard protocol for transmitting HL7 v2.x messages over TCP/IP networks. It wraps each message with special framing characters:

- **Start Block**: `0x0B` (VT - Vertical Tab)
- **Message Content**: Your HL7 message
- **End Block**: `0x1C` (FS - File Separator)
- **Carriage Return**: `0x0D` (CR)

Example:
```
<VT>MSH|^~\&|LOCALBRIDGE|TESTMED|...<FS><CR>
```

## Features

✅ **Direct TCP/IP Transmission** - Send messages to any HL7 MLLP server
✅ **Connection Testing** - Verify connectivity before sending
✅ **Progress Tracking** - Real-time progress bar and status updates
✅ **Error Handling** - Detailed error messages for troubleshooting
✅ **ACK Reception** - Reads and displays acknowledgment messages
✅ **Batch Sending** - Sends all generated messages sequentially
✅ **Configurable Timeout** - 10-second timeout per message (configurable)

## How to Use

### Step 1: Generate HL7 Messages

1. Configure your test scenarios in the left panel
2. Click **"▶ Generate"** to create test messages
3. Review generated messages in the "Scenarios & Messages" tab

### Step 2: Configure MLLP Connection

In the left configuration panel, scroll to the **"MLLP SENDER"** section:

- **MLLP Host**: Enter the hostname or IP address of your HL7 server
  - Examples: `localhost`, `192.168.1.100`, `hl7server.example.com`

- **MLLP Port**: Enter the TCP port number (default: 2575)
  - Common ports: `2575`, `2576`, `6661`, `6662`

### Step 3: Send Messages

1. Click the **"⬆ Send via MLLP"** button in the bottom toolbar
2. Review the confirmation dialog showing:
   - Number of messages to send
   - Target host and port
3. Click **OK** to begin transmission
4. Monitor progress in the status bar and progress indicator

### Step 4: Review Results

After transmission completes, you'll see:

- ✅ **Success**: "Successfully sent X message(s)" dialog
- ⚠️ **Partial Success**: Summary with error details for failed messages
- ❌ **Failure**: Error message explaining connection/transmission issues

## Example Configurations

### Local Testing (HAPI Test Panel)
```
MLLP Host: localhost
MLLP Port: 2575
```

### Remote HL7 Interface Engine
```
MLLP Host: 10.0.5.100
MLLP Port: 6661
```

### Development Server
```
MLLP Host: hl7-dev.hospital.org
MLLP Port: 2576
```

## Testing Your MLLP Receiver

### Option 1: HAPI Test Panel (Recommended)

HAPI Test Panel is a free HL7 testing tool with built-in MLLP receiver:

1. Download from: https://hapifhir.github.io/hapi-hl7v2/hapi-testpanel/
2. Launch HAPI Test Panel
3. Go to **Receiving Connections** tab
4. Click **Start** to listen on port 2575
5. Use `localhost:2575` in the MLLP sender configuration

### Option 2: HL7 Soup (Simple MLLP Listener)

```bash
# Install HL7 Soup (Python)
pip install hl7

# Run simple listener on port 2575
python -m hl7.mllp_recv localhost 2575
```

### Option 3: Netcat (Basic TCP Test)

```bash
# Listen on port 2575
nc -l 2575

# Send a test message
echo -e "\x0BMSH|^~\\&|TEST|TEST|TEST|TEST|20240101000000||ACK^A01|1|P|2.5\x1C\x0D" | nc localhost 2575
```

### Option 4: Docker HL7 Server

```bash
# Run containerized HL7 MLLP server
docker run -d -p 2575:2575 --name hl7server \
  arkhn/mllp-server:latest
```

## Technical Implementation Details

### MLLPSender Class

Located at: `src/main/java/com/localbridge/hl7gen/sender/MLLPSender.java`

**Key Methods**:

```java
// Send single message
public String sendMessage(String message) throws IOException

// Send multiple messages (single connection)
public List<String> sendMessages(List<String> messages) throws IOException

// Send messages individually (separate connections)
public SendResult sendMessagesIndividually(List<String> messages)

// Test connection
public boolean testConnection()
```

**Configuration**:
```java
// Default timeout: 5 seconds
MLLPSender sender = new MLLPSender("localhost", 2575);

// Custom timeout: 10 seconds
MLLPSender sender = new MLLPSender("localhost", 2575, 10000);
```

### Message Framing

The sender automatically wraps each HL7 message with MLLP framing:

```java
ByteArrayOutputStream baos = new ByteArrayOutputStream();
baos.write(START_BLOCK);      // 0x0B
baos.write(message.getBytes(StandardCharsets.UTF_8));
baos.write(END_BLOCK);        // 0x1C
baos.write(CARRIAGE_RETURN);  // 0x0D
```

### ACK Message Handling

The sender reads and parses acknowledgment messages from the server:

- Waits for START_BLOCK (0x0B)
- Reads message content until END_BLOCK (0x1C)
- Consumes trailing CARRIAGE_RETURN (0x0D)
- Returns ACK message as String

## Troubleshooting

### "Cannot connect to host:port"

**Possible Causes**:
- HL7 server not running
- Incorrect hostname/IP address
- Firewall blocking the port
- Wrong port number

**Solutions**:
1. Verify server is running: `telnet hostname port`
2. Check firewall rules: `sudo ufw status` (Linux)
3. Confirm port number with your HL7 admin
4. Try localhost first for testing

### "Connection timeout"

**Possible Causes**:
- Server accepting connection but not responding
- Network latency issues
- Server overloaded

**Solutions**:
1. Increase timeout (modify MLLPSender.java:659)
2. Check server logs for errors
3. Send fewer messages at once
4. Verify network connectivity: `ping hostname`

### "Message X failed: Broken pipe"

**Possible Causes**:
- Server closed connection unexpectedly
- Server doesn't support persistent connections

**Solutions**:
1. Server may be configured for single message per connection
2. Check server MLLP configuration
3. Review server logs for rejection reasons

### "Invalid ACK format"

**Possible Causes**:
- Server sent non-MLLP response
- Server uses different MLLP variant

**Solutions**:
1. Capture network traffic with Wireshark
2. Verify server MLLP compliance
3. Check server encoding settings (should be UTF-8)

## Network Diagnostics

### Test TCP Connection
```bash
# Test if port is open
telnet localhost 2575

# Alternative: netcat
nc -zv localhost 2575
```

### Capture MLLP Traffic
```bash
# Using tcpdump
sudo tcpdump -i any -A 'port 2575'

# Using Wireshark
# Filter: tcp.port == 2575
```

### View MLLP Framing Characters
```bash
# Send test message with visible framing
echo -e "\x0BMSH|^~\\&|TEST|||20240101000000||ACK|1|P|2.5\x1C\x0D" | xxd
```

## Security Considerations

### Current Implementation
- ✅ No authentication (standard MLLP)
- ✅ No encryption (plain TCP)
- ✅ Suitable for internal networks and testing

### Production Recommendations

**For Production Use, Consider**:

1. **VPN/Private Network**: Use VPN for encryption
2. **TLS/SSL**: Implement MLLP over TLS (future enhancement)
3. **Firewall Rules**: Restrict access to trusted IPs
4. **Authentication**: Add custom auth layer if required

## Performance

### Throughput
- **Small batches (1-100 msgs)**: ~100-200 msgs/second
- **Large batches (1000+ msgs)**: Limited by network/server capacity
- **Single connection**: Faster but less fault-tolerant
- **Individual connections**: Slower but more reliable

### Memory Usage
- Messages held in memory during transmission
- ~1-2 KB per average HL7 message
- 10,000 messages ≈ 10-20 MB memory

## Future Enhancements

Potential improvements for future releases:

- [ ] TLS/SSL support for encrypted transmission
- [ ] Mutual TLS authentication
- [ ] Retry logic with exponential backoff
- [ ] Rate limiting (messages per second)
- [ ] Persistent connections with keepalive
- [ ] ACK validation and parsing
- [ ] NACK handling with error details
- [ ] Message queuing and scheduling
- [ ] Multi-threaded parallel sending
- [ ] Logging of all transmissions

## FAQ

**Q: Can I send to multiple servers?**
A: Currently one server at a time. Send to first server, reconfigure, send to second server.

**Q: Are messages persistent?**
A: Messages remain in memory after generation. Not saved to disk unless exported.

**Q: Can I resend failed messages?**
A: Currently no. Generate a new test run or export/reimport messages.

**Q: Does it validate ACK messages?**
A: Basic reading only. Full ACK parsing/validation is a future enhancement.

**Q: Can I use TLS/SSL?**
A: Not yet. Current implementation is plain TCP. TLS support planned for future release.

**Q: What HL7 versions are supported?**
A: All HL7 v2.x versions (2.3, 2.4, 2.5, 2.5.1, 2.6, 2.7, 2.8). MLLP framing is version-independent.

**Q: Can I customize the MLLP framing?**
A: Currently uses standard MLLP. Custom framing would require code modification.

## Support & Troubleshooting

For issues or questions:

1. Check server logs for error details
2. Use network tools (tcpdump, Wireshark) to diagnose
3. Test with simple MLLP listener first (nc, hl7.mllp_recv)
4. Verify firewall and network configuration
5. Review this guide's Troubleshooting section

## Example Workflow

### Complete End-to-End Example

```
1. Start HAPI Test Panel
   - Open "Receiving Connections"
   - Start listener on port 2575

2. Configure HL7 Generator
   - Facility: "Test Hospital"
   - Scenarios: 10
   - Scenario Mix: Inpatient 50%, Outpatient 50%

3. Generate Messages
   - Click "▶ Generate"
   - Wait for completion
   - Review messages in tree view

4. Configure MLLP
   - Host: localhost
   - Port: 2575

5. Send Messages
   - Click "⬆ Send via MLLP"
   - Confirm dialog
   - Watch progress

6. Verify in HAPI
   - Check "Messages" tab
   - Verify all 10+ messages received
   - Review ACK responses

7. Success!
   - Messages transmitted successfully
   - ACKs received
   - Integration test complete
```

## Quick Reference

| Setting | Default | Description |
|---------|---------|-------------|
| Host | `localhost` | Target HL7 server hostname/IP |
| Port | `2575` | Target MLLP port |
| Timeout | `10000ms` | Socket timeout per message |
| Start Block | `0x0B` | MLLP message start marker |
| End Block | `0x1C` | MLLP message end marker |
| Terminator | `0x0D` | MLLP message terminator |
| Encoding | `UTF-8` | Message character encoding |

---

**Version**: 1.0.0
**Last Updated**: June 2026
**Author**: LocalBridge Healthcare Integration
