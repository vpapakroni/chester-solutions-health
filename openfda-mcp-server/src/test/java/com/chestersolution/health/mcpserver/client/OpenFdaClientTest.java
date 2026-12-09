package com.chestersolution.health.mcpserver.client;

import com.chestersolution.health.mcpserver.client.OpenFdaClient.LabelResult;
import com.chestersolution.health.mcpserver.client.OpenFdaClient.OpenFdaInfo;
import com.chestersolution.health.mcpserver.model.DrugLabel;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class OpenFdaClientTest {

    // ---------- Unit tests: matching logic, no network ----------

    private static LabelResult label(String brand, String generic) {
        return new LabelResult(new OpenFdaInfo(List.of(brand), List.of(generic), List.of("Maker")),
                null, null, List.of("warning text for " + brand), null, null, null, null);
    }

    @Test
    void prefersExactBrandOverCombinationProduct() {
        List<LabelResult> results = List.of(
                label("Advil Dual Action with Acetaminophen", "IBUPROFEN AND ACETAMINOPHEN"),
                label("Advil PM", "IBUPROFEN AND DIPHENHYDRAMINE CITRATE"),
                label("Advil", "IBUPROFEN"));

        LabelResult best = OpenFdaClient.pickBestMatch("advil", results);

        assertEquals("Advil", best.openfda().brandName().get(0));
    }

    @Test
    void prefersSingleIngredientForGenericName() {
        List<LabelResult> results = List.of(
                label("Some Combo", "IBUPROFEN AND FAMOTIDINE"),
                label("Store Brand Ibuprofen", "IBUPROFEN"));

        LabelResult best = OpenFdaClient.pickBestMatch("ibuprofen", results);

        assertEquals("IBUPROFEN", best.openfda().genericName().get(0));
    }

    @Test
    void keepsFirstResultWhenScoresTie() {
        List<LabelResult> results = List.of(label("Brand A", "X"), label("Brand B", "X"));

        assertEquals("Brand A", OpenFdaClient.pickBestMatch("zzz", results).openfda().brandName().get(0));
    }

    // ---------- Integration tests: call the real openFDA API ----------

    private final OpenFdaClient client =
            new OpenFdaClient(System.getenv().getOrDefault("OPENFDA_API_KEY", ""));

    @Test
    void advilReturnsPlainAdvilNotCombination() {
        Optional<DrugLabel> label = client.getDrugLabel("advil");

        assertTrue(label.isPresent(), "Expected a label for advil");
        System.out.println("Picked: " + label.get().brandName() + " / " + label.get().genericName());
        assertFalse(label.get().genericName().toUpperCase().contains("ACETAMINOPHEN"),
                "Should not pick Advil Dual Action (ibuprofen + acetaminophen)");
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
