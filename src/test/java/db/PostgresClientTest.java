package db;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;


class PostgresClientTest {
    @Test
    public void testCreateStartupMessage() {
        PostgresClient client = new PostgresClient();
        byte[] msg = client.createStartupMessage("testUser", "testDb");

        // Длина сообщения в первых 4 байтах
        int length = ByteBuffer.wrap(msg, 0, 4).getInt();
        assertEquals(length, msg.length);

        // Проверим, что внутри есть нужные строки
        String str = new String(msg, StandardCharsets.UTF_8);
        assertTrue(str.contains("user"));
        assertTrue(str.contains("testUser"));
        assertTrue(str.contains("database"));
        assertTrue(str.contains("testDb"));
        assertTrue(str.contains("client_encoding"));
        assertTrue(str.contains("UTF8"));
    }

    // Тест sendSaslResponse пишет правильные байты
    @Test
    public void testSendSaslResponse() throws IOException {
        PostgresClient client = new PostgresClient();
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        String mechanism = "SCRAM-SHA-256";
        String response = "client-first-message";

        client.sendSaslResponse(out, mechanism, response);

        byte[] data = out.toByteArray();

        assertEquals('p', data[0]);

        int len = ByteBuffer.wrap(data, 1, 4).getInt();
        assertEquals(len, data.length - 1);

        String content = new String(data, 5, data.length - 5, StandardCharsets.UTF_8);
        assertTrue(content.contains(mechanism));
        assertTrue(content.contains(response));
    }

    @Test
    public void testReadMessage() throws Exception {
        PostgresClient client = new PostgresClient();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write('R'); // тип
        byte[] body = "12345678".getBytes(StandardCharsets.UTF_8);
        int len = 4 + body.length;
        out.write(ByteBuffer.allocate(4).putInt(len).array());
        out.write(body);
        byte[] fullMsg = out.toByteArray();

        ByteArrayInputStream in = new ByteArrayInputStream(fullMsg);

        PostgresClient.Message msg = client.readMessage(in);

        assertEquals('R', msg.type);
        assertArrayEquals(body, msg.body);
    }
}