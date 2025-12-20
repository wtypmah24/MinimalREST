package db;

public enum PgMessageType {
    //Backend -- Frontend
    AUTHENTICATION('R'),
    ERROR('E'),
    READY_FOR_QUERY('Z'),
    DATA_ROW('D'),
    COMMAND_COMPLETE('C'),
    PARAMETER_STATUS('S'),
    ROW_DESCRIPTION('T'),
    EMPTY_QUERY_RESPONSE('I'),
    NOTICE_RESPONSE('N'),

    //Frontend -- Backend
    QUERY('Q'),
    PARSE('P'),
    BIND('B'),
    SYNC('S'),
    EXECUTE('E'),

    PARSE_COMPLETE('1'),
    BIND_COMPLETE('2'),

    UNKNOWN('\0');

    private final char code;

    PgMessageType(char code) {
        this.code = code;
    }

    public char getCode() {
        return code;
    }

    public static PgMessageType fromChar(char c) {
        for (PgMessageType t : values()) {
            if (t.code == c) return t;
        }
        return UNKNOWN;
    }
}

