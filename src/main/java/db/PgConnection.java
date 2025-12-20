package db;

import annotations.Component;
import annotations.Inject;

@Component
public class PgConnection implements AutoCloseable {
    private final PgClientPool pool;
    private final PostgresClient client;
    private final PgQueryExecutor executor;

    @Inject
    public PgConnection(PgClientPool pool) throws InterruptedException {
        this.pool = pool;
        this.client = pool.borrowClient();
        this.executor = new PgQueryExecutor(client.getInputStream(), client.getOutputStream());
    }

    public String executePrepared(String sql, Object... params) throws Exception {
        return executor.executePreparedStatement(sql, params);
    }

    @Override
    public void close() throws Exception {
        pool.returnClient(client);
    }
}

