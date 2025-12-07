package db;

import java.io.InputStream;
import java.io.OutputStream;

public class SaslAuthenticator {

    private final ScramSha256Client scram;

    public SaslAuthenticator(String user, String password) {
        this.scram = new ScramSha256Client(user, password);
    }

    public ScramSha256Client getScram() {
        return scram;
    }

    public void performAuthentication(InputStream in, OutputStream out) throws Exception {
        PgMessageReader reader = new PgMessageReader(in);

        for (SaslStep step : SaslStep.values()) {
            step.process(this, reader, out);
        }
    }
}


