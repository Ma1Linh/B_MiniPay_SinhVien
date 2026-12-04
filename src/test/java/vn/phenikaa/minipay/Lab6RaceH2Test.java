package vn.phenikaa.minipay;

import java.util.UUID;
import vn.phenikaa.minipay.store.*;

/** Lab 6 trên H2: cùng các test tranh chấp nhưng qua giao dịch CSDL thật (SELECT ... FOR UPDATE theo thứ tự id). */
class Lab6RaceH2Test extends Lab6RaceTest {
    @Override protected Repository newRepository() {
        String url = "jdbc:h2:mem:race" + UUID.randomUUID().toString().replace("-", "") + ";DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=20000";
        return new JdbcRepository(new SimpleDataSource(url, "sa", ""));
    }
}
