package ua.nupp.k202.server;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ua.nupp.k202.dao.InMemoryWarehouseDao;
import ua.nupp.k202.dao.JdbcWarehouseDao;
import ua.nupp.k202.dao.WarehouseDao;
import ua.nupp.k202.service.WarehouseService;

public class ServerMain {

    private static final Logger log = LoggerFactory.getLogger(ServerMain.class);

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("SERVER_PORT", "8080"));
        boolean useMemory = Boolean.parseBoolean(System.getenv().getOrDefault("USE_IN_MEMORY_DAO", "false"));

        WarehouseDao dao;
        if (useMemory) {
            dao = new InMemoryWarehouseDao();
            log.info("Використовується InMemoryWarehouseDao");
        } else {
            String dbUrl = System.getenv().getOrDefault(
                    "DB_URL",
                    "jdbc:mysql://localhost:3306/warehouse_replenishment_db?useSSL=false&serverTimezone=UTC"
            );
            String dbUser = System.getenv().getOrDefault("DB_USER", "root");
            String dbPass = System.getenv().getOrDefault("DB_PASSWORD", "root");
            dao = new JdbcWarehouseDao(dbUrl, dbUser, dbPass);
            log.info("Використовується JdbcWarehouseDao з підключенням до {}", dbUrl);
        }

        WarehouseService service = new WarehouseService(dao);
        WarehouseHttpServer server = new WarehouseHttpServer(port, service);
        server.start();
    }
}
