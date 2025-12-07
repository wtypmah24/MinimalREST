package db;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;

/**
 * <a href="https://www.postgresql.org/docs/current/protocol-message-formats.html">Read more</a>
 */
public class PostgresClient implements AutoCloseable {
    private final String host;
    private final int port;
    private final String user;
    private final String database;

    private Socket socket;
    private InputStream in;
    private OutputStream out;

    private final SaslAuthenticator saslAuthenticator;

    /**
     * Constructs a new PostgresClient with connection parameters.
     *
     * @param host     the PostgreSQL server host
     * @param port     the PostgreSQL server port
     * @param user     username for authentication
     * @param password password for authentication
     * @param database database name to connect to
     */
    public PostgresClient(String host, int port, String user, String password, String database) {
        this.host = host;
        this.port = port;
        this.user = user;
        this.database = database;
        this.saslAuthenticator = new SaslAuthenticator(user, password);
    }

    /**
     * Establishes a connection to the PostgreSQL server, performs startup handshake
     * and SCRAM-SHA-256 authentication, and waits for authentication confirmation.
     *
     * @throws Exception if connection or authentication fails
     */
    public void connect() throws Exception {
        System.out.println("[connect] Connecting to " + host + ":" + port);

        // Create a TCP socket and obtain input/output streams for communication
        socket = new Socket(host, port);
        in = socket.getInputStream();
        out = socket.getOutputStream();

        System.out.println("[connect] Socket created, streams obtained");

        // Send PostgreSQL startup message including user and database info
        System.out.println("[connect] Sending startup message");
        PgMessageWriter.sendStartupMessage(out, user, database);

        // Perform SCRAM-SHA-256 authentication over the socket streams
        System.out.println("[connect] Performing SCRAM-SHA-256 authentication");
        saslAuthenticator.performAuthentication(in, out);

        // Wait for the server to send AuthenticationOk and ReadyForQuery messages
        System.out.println("[connect] Waiting for AuthenticationOk message");
        PgQueryExecutor.waitForAuthenticationOk(in);

        System.out.println("[connect] Connection and authentication completed successfully");
    }

    /**
     * Returns the InputStream associated with the connected socket.
     *
     * @return InputStream for reading server responses
     */
    public InputStream getInputStream() {
        return in;
    }

    /**
     * Returns the OutputStream associated with the connected socket.
     *
     * @return OutputStream for sending messages to the server
     */
    public OutputStream getOutputStream() {
        return out;
    }

    /**
     * Closes the underlying socket and associated streams, releasing resources.
     *
     * @throws IOException if an I/O error occurs during closing
     */
    @Override
    public void close() throws IOException {
        if (socket != null) {
            socket.close();
        }
    }
}
