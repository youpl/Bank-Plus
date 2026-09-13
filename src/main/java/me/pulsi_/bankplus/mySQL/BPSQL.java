package me.pulsi_.bankplus.mySQL;

import me.pulsi_.bankplus.economy.BPEconomy;
import me.pulsi_.bankplus.utils.BPLogger;
import me.pulsi_.bankplus.utils.texts.BPFormatter;
import me.pulsi_.bankplus.values.ConfigValues;
import org.bukkit.OfflinePlayer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class BPSQL {

    private static final long RECONNECT_COOLDOWN_MILLIS = 10_000;

    private final BPSQLMethods sqlMethods;
    private String username, password, url;
    private Connection connection;
    private long lastReconnectAttempt = 0;

    public BPSQL() {
        sqlMethods = new BPSQLMethods(this);
    }

    public void setupMySQL() {
        String host = ConfigValues.getSqlHost();
        String port = ConfigValues.getSqlPort();
        String database = ConfigValues.getSqlDatabase();
        username = ConfigValues.getSqlUsername();
        password = ConfigValues.getSqlPassword();

        url = "jdbc:mysql://" + host + ":" + port + "/" + database + "?useSSL=" + ConfigValues.isSqlUsingSSL();

        BPLogger.info("MySQL setup finished!");
    }

    public void fillEmptyRecords(OfflinePlayer p) {
        boolean uuid = ConfigValues.isStoringUUIDs();
        for (String bankName : BPEconomy.nameList()) {
            if (uuid) {
                if (getSqlMethods().get(bankName, "uuid", "uuid", p.getUniqueId().toString()).isEmpty())
                    createNewDefault(bankName, p);
            } else {
                if (getSqlMethods().get(bankName, "account_name", "account_name", p.getName()).isEmpty())
                    createNewDefault(bankName, p);
            }
        }
    }

    public void createNewDefault(String bankName, OfflinePlayer p) {
        getSqlMethods().insertInto(
                bankName,
                p.getUniqueId().toString(),
                p.getName(),
                "1",
                BPFormatter.styleBigDecimal(ConfigValues.getStartAmount()),
                "0",
                "0"
        );
    }

    public void setupTables() {
        for (String bankName : BPEconomy.nameList())
           getSqlMethods().createTable(
                   bankName,
                   "uuid varchar(255)",
                   "account_name varchar(255)",
                   "bank_level varchar(255)",
                   "money varchar(255)",
                   "interest varchar(255)",
                   "debt varchar(255)",
                   "PRIMARY KEY (uuid)"
           );
    }

    /**
     * Whether bankplus currently has a usable database connection.
     * <p>
     * If the connection was silently dropped (MySQL restart, idle timeout, network blip), this
     * transparently attempts to reconnect, at most once every {@value #RECONNECT_COOLDOWN_MILLIS}ms
     * to avoid hammering the database with reconnection attempts on every query.
     */
    public boolean isConnected() {
        if (!ConfigValues.isSqlEnabled()) return false;
        if (hasLiveConnection()) return true;
        return attemptReconnect();
    }

    private boolean hasLiveConnection() {
        if (connection == null) return false;
        try {
            return connection.isValid(2);
        } catch (SQLException e) {
            return false;
        }
    }

    private boolean attemptReconnect() {
        long now = System.currentTimeMillis();
        if (now - lastReconnectAttempt < RECONNECT_COOLDOWN_MILLIS) return false;
        lastReconnectAttempt = now;

        if (connection != null) {
            try {
                connection.close();
            } catch (SQLException ignored) {
            }
        }
        return openConnection("Database connection was lost, reconnected successfully!");
    }

    public void connect() {
        if (hasLiveConnection()) return;
        openConnection("Database successfully connected!");
    }

    private boolean openConnection(String successLog) {
        try {
            connection = DriverManager.getConnection(url, username, password);
            BPLogger.info(successLog);
            return true;
        } catch (SQLException e) {
            BPLogger.warn(e, "Could not connect bankplus to it's database!");
            return false;
        }
    }

    public void disconnect() {
        if (!hasLiveConnection()) return;
        try {
            connection.close();
            connection = null;
            BPLogger.info("Database successfully disconnected!");
        } catch (SQLException e) {
            BPLogger.warn(e, "Could not disconnect bankplus from his database!");
        }
    }

    public Connection getConnection() {
        return connection;
    }

    public BPSQLMethods getSqlMethods() {
        return sqlMethods;
    }
}