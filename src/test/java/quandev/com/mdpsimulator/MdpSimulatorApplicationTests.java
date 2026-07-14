package quandev.com.mdpsimulator;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:mdpsim-context;MODE=PostgreSQL;DATABASE_TO_UPPER=false",
        "pss.bank.webhook.enabled=false"
})
class MdpSimulatorApplicationTests {

    @Test
    void contextLoads() {
    }

}
