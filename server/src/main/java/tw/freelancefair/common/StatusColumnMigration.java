package tw.freelancefair.common;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 一次性欄位轉換（openspec: add-job-cancellation）。
 * 舊版在 MySQL 把 jobs.status、job_applications.status 建成 ENUM，新增的 CANCELLED 存不進去；
 * 這裡改成 VARCHAR(20)。只在 MySQL、且欄位仍是 ENUM 時執行，可重複執行。
 * H2（開發、測試）每次都是新資料庫，不需要轉換。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class StatusColumnMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StatusColumnMigration.class);
    private static final List<String> TABLES = List.of("jobs", "job_applications");
    private final JdbcTemplate jdbc;

    public StatusColumnMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        String product = jdbc.execute((ConnectionCallback<String>) c -> c.getMetaData().getDatabaseProductName());
        if (product == null || !product.toLowerCase().contains("mysql")) {
            return;
        }
        for (String table : TABLES) {
            String type = jdbc.query(
                    "SELECT DATA_TYPE FROM information_schema.COLUMNS "
                            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = 'status'",
                    rs -> rs.next() ? rs.getString(1) : null, table);
            if ("enum".equalsIgnoreCase(type)) {
                // 表名來自上方固定清單，不是使用者輸入
                jdbc.execute("ALTER TABLE " + table + " MODIFY status VARCHAR(20) NOT NULL");
                log.info("{}.status：ENUM 已改為 VARCHAR(20)", table);
            }
        }
    }
}
