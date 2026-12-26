package com.panamamatrix;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point for PanamaMatrix: Off-Heap Quantitative Pricing Engine.
 *
 * <p>Requires Java 21 preview flags at runtime for FFM support:
 * {@code java --enable-preview --enable-native-access=ALL-UNNAMED -jar panama-matrix.jar}
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PanamaMatrixApplication {

    public static void main(String[] args) {
        SpringApplication.run(PanamaMatrixApplication.class, args);
    }
}
