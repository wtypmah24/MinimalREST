package db;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class PgClientPool implements AutoCloseable {
    private final BlockingQueue<PostgresClient> pool;

    public PgClientPool(String host, int port, String user, String password, String database, int poolSize) throws Exception {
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
