package com.wissen.product;

import com.wissen.product.config.ProductProperties;
import com.wissen.product.setup.SampleUsers;
import java.util.Arrays;
import java.util.TimeZone;
import java.util.stream.Stream;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
@EnableConfigurationProperties(ProductProperties.class)
public class Application {

    public static void main(String[] args) {
        // Times are kept in UTC wherever the app runs. The driver also tells the database
        // this zone, and a database can refuse a computer's old name for it.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        if (Arrays.asList(args).contains("setup")) {
            System.exit(setUp(args));
        }
        SpringApplication.run(Application.class, args);
    }

    /** Creates the first users and ends. It answers no requests: the port stays closed. */
    private static int setUp(String[] args) {
        String[] withoutPort = Stream.concat(Arrays.stream(args), Stream.of("--server.port=-1"))
                .toArray(String[]::new);
        try (ConfigurableApplicationContext app =
                SpringApplication.run(Application.class, withoutPort)) {
            // Read here as plain text: errors of Spring's settings classes can show a value.
            app.getBean(SampleUsers.class).create(System.getenv("SETUP_PASSWORDS"));
            return 0;
        } catch (SampleUsers.Refused refused) {
            LoggerFactory.getLogger(Application.class).error(refused.getMessage());
            return 1;
        }
    }
}
