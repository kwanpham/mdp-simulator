package quandev.com.mdpsimulator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class MdpSimulatorApplication {

    public static void main(String[] args) {
        SpringApplication.run(MdpSimulatorApplication.class, args);
    }

}
