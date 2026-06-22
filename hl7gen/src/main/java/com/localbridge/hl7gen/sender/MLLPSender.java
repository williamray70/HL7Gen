package com.localbridge.hl7gen.sender;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * MLLP (Minimal Lower Layer Protocol) sender for transmitting HL7 messages over TCP/IP.
 *
 * MLLP wraps each message with:
 * - Start Block: 0x0B (vertical tab)
 * - Message content
 * - End Block: 0x1C (file separator)
 * - Carriage Return: 0x0D
 */
public class MLLPSender {

    private static final byte START_BLOCK = 0x0B;  // VT
    private static final byte END_BLOCK = 0x1C;    // FS
    private static final byte CARRIAGE_RETURN = 0x0D; // CR

    private final String host;
    private final int port;
    private final int timeout;

    public MLLPSender(String host, int port) {
        this(host, port, 5000);
    }

    public MLLPSender(String host, int port, int timeoutMs) {
        this.host = host;
        this.port = port;
        this.timeout = timeoutMs;
    }

    /**
     * Send a single HL7 message via MLLP
     * @param message The HL7 message to send
     * @return Response from the server (ACK message)
     * @throws IOException if connection or transmission fails
     */
    public String sendMessage(String message) throws IOException {
        try (Socket socket = new Socket(host, port)) {
            socket.setSoTimeout(timeout);

            OutputStream out = socket.getOutputStream();
            InputStream in = socket.getInputStream();

            // Wrap message with MLLP framing
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            baos.write(START_BLOCK);
            baos.write(message.getBytes(StandardCharsets.UTF_8));
            baos.write(END_BLOCK);
            baos.write(CARRIAGE_RETURN);

            // Send the message
            out.write(baos.toByteArray());
            out.flush();

            // Read the response
            String response = readMLLPMessage(in);

            return response;
        }
    }

    /**
     * Send multiple HL7 messages over a single connection
     * @param messages List of HL7 messages to send
     * @return List of responses (ACK messages)
     * @throws IOException if connection or transmission fails
     */
    public List<String> sendMessages(List<String> messages) throws IOException {
        List<String> responses = new ArrayList<>();

        try (Socket socket = new Socket(host, port)) {
            socket.setSoTimeout(timeout);

            OutputStream out = socket.getOutputStream();
            InputStream in = socket.getInputStream();

            for (String message : messages) {
                // Wrap message with MLLP framing
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                baos.write(START_BLOCK);
                baos.write(message.getBytes(StandardCharsets.UTF_8));
                baos.write(END_BLOCK);
                baos.write(CARRIAGE_RETURN);

                // Send the message
                out.write(baos.toByteArray());
                out.flush();

                // Read the response
                String response = readMLLPMessage(in);
                responses.add(response);
            }
        }

        return responses;
    }

    /**
     * Send multiple HL7 messages with individual connections (more reliable but slower)
     * @param messages List of HL7 messages to send
     * @return SendResult containing success count and any errors
     */
    public SendResult sendMessagesIndividually(List<String> messages) {
        int successCount = 0;
        List<String> errors = new ArrayList<>();

        for (int i = 0; i < messages.size(); i++) {
            try {
                sendMessage(messages.get(i));
                successCount++;
            } catch (IOException e) {
                errors.add("Message " + (i + 1) + ": " + e.getMessage());
            }
        }

        return new SendResult(successCount, messages.size(), errors);
    }

    /**
     * Read an MLLP-wrapped message from the input stream
     */
    private String readMLLPMessage(InputStream in) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        // Read until we get the start block
        int b = in.read();
        if (b != START_BLOCK) {
            throw new IOException("Expected START_BLOCK (0x0B) but got: 0x" + Integer.toHexString(b));
        }

        // Read message content until end block
        while ((b = in.read()) != -1) {
            if (b == END_BLOCK) {
                // Read the trailing CR
                in.read();
                break;
            }
            baos.write(b);
        }

        return baos.toString(StandardCharsets.UTF_8);
    }

    /**
     * Test connection to the MLLP server
     * @return true if connection successful
     */
    public boolean testConnection() {
        try (Socket socket = new Socket(host, port)) {
            socket.setSoTimeout(timeout);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    /**
     * Result of sending multiple messages
     */
    public static class SendResult {
        private final int successCount;
        private final int totalCount;
        private final List<String> errors;

        public SendResult(int successCount, int totalCount, List<String> errors) {
            this.successCount = successCount;
            this.totalCount = totalCount;
            this.errors = errors;
        }

        public int getSuccessCount() {
            return successCount;
        }

        public int getTotalCount() {
            return totalCount;
        }

        public int getFailureCount() {
            return totalCount - successCount;
        }

        public List<String> getErrors() {
            return errors;
        }

        public boolean isFullSuccess() {
            return successCount == totalCount;
        }

        public String getSummary() {
            if (isFullSuccess()) {
                return "Successfully sent " + totalCount + " message(s)";
            } else {
                return "Sent " + successCount + " of " + totalCount + " messages (" +
                       getFailureCount() + " failed)";
            }
        }
    }
}
