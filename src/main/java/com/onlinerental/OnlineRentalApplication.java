package com.onlinerental;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point for the JDBC-backed rental REST API. */
@SpringBootApplication
public class OnlineRentalApplication {
    /** Creates the root configuration that Spring uses to discover rental components. */
    public OnlineRentalApplication() { }

    /**
     * Starts the embedded HTTP server.
     *
     * @param args Spring command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(OnlineRentalApplication.class, args);
    }
}
