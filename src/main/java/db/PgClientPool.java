package db;

import annotations.Component;
import utils.PropsUtils;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

@Component
public class PgClientPool implements AutoCloseable {
    private final BlockingQueue<PostgresClient> pool;

    public PgClientPool() throws Exception {
        int poolSize = Integer.parseInt(PropsUtils.get("db.poolSize", String.valueOf(2)));
        String host = PropsUtils.get("db.host", "localhost");
        String user = PropsUtils.get("db.user", "taras");
        String database = PropsUtils.get("db.database", "mini_rest");
        String password = PropsUtils.get("db.password", "taras");
        int port = Integer.parseInt(PropsUtils.get("db.port", "5432"));

        pool = new ArrayBlockingQueue<>(poolSize);

        for (int i = 0; i < poolSize; i++) {

            PostgresClient client = new PostgresClient(host, port, user, password, database);
            client.connect();

            boolean offered = pool.offer(client);
            if (!offered) {
                throw new IllegalStateException("Failed to add client to the pool during initialization");
            }
        }
    }

    public PostgresClient borrowClient() throws InterruptedException {
        return pool.take();
    }

    public void returnClient(PostgresClient client) throws InterruptedException {
        if (client != null) {
            pool.put(client);
        }
    }


    @Override
    public void close() throws Exception {
        for (PostgresClient client : pool) {
            client.close();
        }
    }
}
