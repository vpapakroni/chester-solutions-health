package com.chestersolution.health.mcpserver.client;

import com.chestersolution.health.mcpserver.model.DrugLabel;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test: calls the real openFDA API, so it needs internet access.
 * Uses OPENFDA_API_KEY from the environment if set (works without it for light testing).
 */
class OpenFdaClientTest {

    private final OpenFdaClient client =
            new OpenFdaClient(System.getenv().getOrDefault("OPENFDA_API_KEY", ""));

    @Test
    void findsRealDrugLabel() {
        Optional<DrugLabel> label = client.getDrugLabel("advil");

        assertTrue(label.isPresent(), "Expected a label for advil");
        assertNotNull(label.get().warnings(), "Expected warnings text");
        System.out.println(label.get().warnings().substring(0, Math.min(300, label.get().warnings().length())));
    }

    @Test
    void unknownDrugReturnsEmpty() {
        assertTrue(client.getDrugLabel("zzzfakedrug").isEmpty());
    }

    @Test
    void blankNameReturnsEmpty() {
        assertTrue(client.getDrugLabel("  ").isEmpty());
    }
}
