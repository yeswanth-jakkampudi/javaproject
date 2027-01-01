package com.panamamatrix.persistence;

import com.panamamatrix.dto.PricingWorkflowRequest;
import com.panamamatrix.dto.PricingWorkflowResponse;
import com.panamamatrix.entity.PricingRequestStatus;
import com.panamamatrix.pricing.EngineType;
import com.panamamatrix.pricing.OptionType;
import com.panamamatrix.repository.FinancialInstrumentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * End-to-end integration test covering the complete HTTP -> Controller -> Service ->
 * Pricing Engine -> PostgreSQL -> History retrieval workflow.
 *
 * <p>Requires {@code DB_PASSWORD} set against a running local PostgreSQL instance.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".+")
class EndToEndPricingWorkflowIT {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private FinancialInstrumentRepository instrumentRepository;

    @Test
    void executesWorkflowPersistsRecordsAndFetchesHistory() {
        PricingWorkflowRequest payload = new PricingWorkflowRequest(
                null, "AAPL", EngineType.HEAP, OptionType.CALL,
                100.0, 100.0, 1.0, 0.05, 0.20, 0.0
        );

        ResponseEntity<PricingWorkflowResponse> created = restTemplate.postForEntity(
                "/api/pricing/workflow", payload, PricingWorkflowResponse.class);

        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        PricingWorkflowResponse body = created.getBody();
        assertThat(body).isNotNull();
        assertThat(body.requestId()).isNotNull();
        assertThat(body.resultId()).isNotNull();
        assertThat(body.instrumentId()).isNotNull();
        assertThat(body.status()).isEqualTo(PricingRequestStatus.COMPLETED);
        assertThat(body.computedPrice()).isCloseTo(10.4506, within(1e-3));

        try {
            ResponseEntity<PricingWorkflowResponse> historyEntry = restTemplate.getForEntity(
                    "/api/pricing/history/{requestId}",
                    PricingWorkflowResponse.class,
                    body.requestId()
            );
            assertThat(historyEntry.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(historyEntry.getBody()).isNotNull();
            assertThat(historyEntry.getBody().resultId()).isEqualTo(body.resultId());
            assertThat(historyEntry.getBody().computedPrice()).isCloseTo(10.4506, within(1e-3));
        } finally {
            // Clean up created instrument (cascades to pricing_requests and pricing_results_v3)
            instrumentRepository.deleteById(body.instrumentId());
        }
    }

    @Test
    void rejectsInvalidSpotPriceWith400ProblemDetail() {
        PricingWorkflowRequest invalidPayload = new PricingWorkflowRequest(
                null, "AAPL", EngineType.HEAP, OptionType.CALL,
                -5.0, 100.0, 1.0, 0.05, 0.20, 0.0
        );

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/pricing/workflow", invalidPayload, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("Validation Failed");
    }
}
