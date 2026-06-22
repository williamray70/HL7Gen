#!/usr/bin/env python3
"""
Simple MLLP Test Server for HL7 Message Testing

This script creates a basic MLLP server that:
1. Listens on a TCP port (default: 2575)
2. Receives MLLP-framed HL7 messages
3. Parses and displays received messages
4. Sends back ACK acknowledgments

Usage:
    python3 test_mllp_server.py [port]

Example:
    python3 test_mllp_server.py 2575
"""

import socket
import sys
from datetime import datetime

# MLLP Protocol Constants
START_BLOCK = b'\x0b'  # VT (Vertical Tab)
END_BLOCK = b'\x1c'    # FS (File Separator)
CARRIAGE_RETURN = b'\x0d'  # CR

class MLLPServer:
    def __init__(self, host='0.0.0.0', port=2575):
        self.host = host
        self.port = port
        self.message_count = 0

    def start(self):
        """Start the MLLP server"""
        with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as server_socket:
            server_socket.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            server_socket.bind((self.host, self.port))
            server_socket.listen(5)

            print("=" * 70)
            print(f"MLLP Test Server Started")
            print(f"Listening on {self.host}:{self.port}")
            print(f"Time: {datetime.now().strftime('%Y-%m-%d %H:%M:%S')}")
            print("=" * 70)
            print("\nWaiting for connections...\n")

            try:
                while True:
                    client_socket, address = server_socket.accept()
                    print(f"\n{'='*70}")
                    print(f"New connection from {address[0]}:{address[1]}")
                    print(f"{'='*70}")

                    try:
                        self.handle_client(client_socket)
                    except Exception as e:
                        print(f"❌ Error handling client: {e}")
                    finally:
                        client_socket.close()
                        print(f"\nConnection closed from {address[0]}:{address[1]}")

            except KeyboardInterrupt:
                print("\n\nShutting down server...")
                print(f"Total messages received: {self.message_count}")

    def handle_client(self, client_socket):
        """Handle messages from a connected client"""
        while True:
            try:
                # Read MLLP-framed message
                message = self.read_mllp_message(client_socket)

                if not message:
                    break  # Client disconnected

                self.message_count += 1

                # Display received message
                self.display_message(message, self.message_count)

                # Generate and send ACK
                ack = self.generate_ack(message, self.message_count)
                self.send_mllp_message(client_socket, ack)

                print(f"✅ ACK sent\n")

            except socket.timeout:
                print("⏱  Socket timeout - no data received")
                break
            except ConnectionResetError:
                print("❌ Connection reset by peer")
                break

    def read_mllp_message(self, client_socket):
        """Read an MLLP-framed message from the socket"""
        # Read start block
        start = client_socket.recv(1)
        if not start:
            return None

        if start != START_BLOCK:
            print(f"⚠️  Warning: Expected START_BLOCK (0x0B) but got {start.hex()}")

        # Read message content until end block
        message_bytes = bytearray()
        while True:
            byte = client_socket.recv(1)
            if not byte:
                break

            if byte == END_BLOCK:
                # Read trailing CR
                client_socket.recv(1)
                break

            message_bytes.extend(byte)

        return message_bytes.decode('utf-8', errors='replace')

    def send_mllp_message(self, client_socket, message):
        """Send an MLLP-framed message"""
        framed = START_BLOCK + message.encode('utf-8') + END_BLOCK + CARRIAGE_RETURN
        client_socket.sendall(framed)

    def display_message(self, message, count):
        """Display received HL7 message in a formatted way"""
        print(f"\n📨 Message #{count} received at {datetime.now().strftime('%H:%M:%S')}")
        print("-" * 70)

        # Parse basic HL7 info
        segments = message.split('\r')

        for segment in segments:
            if not segment:
                continue

            fields = segment.split('|')
            segment_id = fields[0] if fields else "???"

            # Highlight important segments
            if segment_id == 'MSH':
                msg_type = fields[8] if len(fields) > 8 else "UNKNOWN"
                msg_id = fields[9] if len(fields) > 9 else "UNKNOWN"
                print(f"  MSH: Type={msg_type}, ID={msg_id}")
            elif segment_id == 'PID':
                patient_id = fields[3] if len(fields) > 3 else "UNKNOWN"
                patient_name = fields[5] if len(fields) > 5 else "UNKNOWN"
                print(f"  PID: ID={patient_id}, Name={patient_name}")
            elif segment_id == 'PV1':
                patient_class = fields[2] if len(fields) > 2 else "UNKNOWN"
                location = fields[3] if len(fields) > 3 else "UNKNOWN"
                print(f"  PV1: Class={patient_class}, Location={location}")
            else:
                print(f"  {segment_id}: {len(fields)} fields")

        print("-" * 70)
        print("\nFull Message:")
        print("-" * 70)
        for i, segment in enumerate(segments, 1):
            if segment:
                print(f"{i:2d}. {segment}")
        print("-" * 70)

    def generate_ack(self, message, count):
        """Generate an ACK acknowledgment message"""
        # Parse original message to extract necessary fields
        segments = message.split('\r')
        msh_fields = segments[0].split('|') if segments else []

        # Extract from original MSH
        sending_app = msh_fields[4] if len(msh_fields) > 4 else "UNKNOWN"
        sending_facility = msh_fields[5] if len(msh_fields) > 5 else "UNKNOWN"
        receiving_app = msh_fields[2] if len(msh_fields) > 2 else "UNKNOWN"
        receiving_facility = msh_fields[3] if len(msh_fields) > 3 else "UNKNOWN"
        msg_control_id = msh_fields[9] if len(msh_fields) > 9 else f"ACK{count:06d}"
        version = msh_fields[11] if len(msh_fields) > 11 else "2.5.1"

        timestamp = datetime.now().strftime('%Y%m%d%H%M%S')
        ack_id = f"ACK{count:08d}"

        # Build ACK message (swap sender/receiver)
        msh = f"MSH|^~\\&|{sending_app}|{sending_facility}|{receiving_app}|{receiving_facility}|{timestamp}||ACK|{ack_id}|P|{version}"
        msa = f"MSA|AA|{msg_control_id}|Message accepted and processed"

        return msh + '\r' + msa + '\r'


def main():
    """Main entry point"""
    port = 2575

    # Get port from command line if provided
    if len(sys.argv) > 1:
        try:
            port = int(sys.argv[1])
        except ValueError:
            print(f"Invalid port: {sys.argv[1]}")
            print("Usage: python3 test_mllp_server.py [port]")
            sys.exit(1)

    # Validate port range
    if port < 1 or port > 65535:
        print(f"Port must be between 1 and 65535")
        sys.exit(1)

    # Start server
    server = MLLPServer(host='0.0.0.0', port=port)
    server.start()


if __name__ == '__main__':
    main()
