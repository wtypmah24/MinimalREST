package db;

public record Message(PgMessageType type, byte[] body) {}
