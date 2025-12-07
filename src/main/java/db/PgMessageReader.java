package db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;

public class PgMessageReader {
    // Length of the message header: 1 byte for message type + 4 bytes for message length
    private static final int HEADER_LENGTH = 5;
    // Size of the length field in bytes
    private static final int LENGTH_FIELD_SIZE = 4;

    private final InputStream in;

    public PgMessageReader(InputStream in) {
        this.in = in;
    }

    /**
     * Reads a full PostgreSQL protocol message from the input stream.
     * The message consists of:
     * - 1 byte: message type
     * - 4 bytes: message length (including length bytes but excluding type byte)
     * - (length - 4) bytes: message body
     *
     * @return a Message object containing the message type and body bytes
     * @throws IOException if there is an I/O error or protocol violation
     */
    public Message readMessage() throws IOException {
        // Read the fixed-length header first
        byte[] header = readFully(HEADER_LENGTH);

        // Extract the message type character from the first byte
        // Convert to enum representation for better type safety and readability
        PgMessageType type = PgMessageType.fromChar((char) header[0]);

        // Read the message length from the next 4 bytes
        int length = ByteBuffer.wrap(header, 1, LENGTH_FIELD_SIZE).getInt();
        if (length < LENGTH_FIELD_SIZE)
            throw new IOException("Invalid message length: " + length);

        // Read the message body of length (length - 4) bytes
        byte[] body = readFully(length - LENGTH_FIELD_SIZE);
        if (body.length != length - LENGTH_FIELD_SIZE)
            throw new IOException("Insufficient data for message body");

        // Return a new Message object encapsulating the message type and body
        return new Message(type, body);
    }

    /**
     * Reads exactly 'length' bytes from the InputStream, blocking until all bytes are read.
     *
     * @param length number of bytes to read
     * @return byte array containing the data read
     * @throws IOException if the stream is closed before reading all bytes
     */
    private byte[] readFully(int length) throws IOException {
        byte[] data = new byte[length];
        int offset = 0;
        while (offset < length) {
            int read = in.read(data, offset, length - offset);
            if (read == -1)
                throw new IOException("Stream closed prematurely");
            offset += read;
        }
        return data;
    }

    /**
     * Helper method to read a 4-byte integer from a byte array at a given offset.
     *
     * @param bytes  the byte array
     * @param offset the starting offset within the array
     * @return the integer value read
     */
    public static int readInt(byte[] bytes, int offset) {
        return ByteBuffer.wrap(bytes, offset, LENGTH_FIELD_SIZE).getInt();
    }
}

