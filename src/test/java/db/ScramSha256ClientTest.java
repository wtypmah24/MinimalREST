package db;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ScramSha256ClientTest {
    private final String user = "testuser";
    private final String password = "testpassword";

    @Test
    void testCreateClientFirstMessage() {
        ScramSha256Client client = new ScramSha256Client(user, password);
        String msg = client.createClientFirstMessage();
        assertTrue(msg.startsWith("n,,"), "Client-first-message should start with 'n,,'");

        assertTrue(msg.contains("n=" + user));
        assertTrue(msg.contains("r="));
    }

    @Test
    void testParseAttribute() {
        ScramSha256Client client = new ScramSha256Client(user, password);

        String serverFirstMessage = "r=clientnonce12345,s=c2FsdFNhbXBsZQ==,i=4096";
        assertEquals("clientnonce12345", client.parseAttribute(serverFirstMessage, "r"));
        assertEquals("c2FsdFNhbXBsZQ==", client.parseAttribute(serverFirstMessage, "s"));
        assertEquals("4096", client.parseAttribute(serverFirstMessage, "i"));
        assertNull(client.parseAttribute(serverFirstMessage, "x"));
    }

    @Test
    void testCreateClientFinalMessageAndVerifyServerSignature() throws Exception {
        ScramSha256Client client = new ScramSha256Client(user, password);
        client.createClientFirstMessage();

        String serverFirstMessage = "r=" + client.clientNonce + "abcdef,s=c2FsdA==,i=4096";

        String clientFinalMsg = client.createClientFinalMessage(serverFirstMessage);

        assertTrue(clientFinalMsg.startsWith("c=biws,r="));
        assertTrue(clientFinalMsg.contains(",p="));


        String serverFinalMessage = "v=" + client.serverSignature;
        assertDoesNotThrow(() -> client.verifyServerFinalMessage(serverFinalMessage));

        String badServerFinalMessage = "v=invalidsignature";
        Exception ex = assertThrows(RuntimeException.class,
                () -> client.verifyServerFinalMessage(badServerFinalMessage));
        assertEquals("Server signature verification failed", ex.getMessage());
    }
}