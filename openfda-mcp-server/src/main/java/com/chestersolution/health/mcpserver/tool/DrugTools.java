package com.chestersolution.health.mcpserver.tool;

import com.chestersolution.health.mcpserver.client.OpenFdaClient;
import com.chestersolution.health.mcpserver.model.DrugLabel;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

/**
 * MCP tools exposed to AI clients (Claude Desktop, assistant-api, ...).
 * The @Tool description is what the AI model reads to decide when to call it, so keep it clear.
 */
@Service
public class DrugTools {

    private final OpenFdaClient openFdaClient;

    public DrugTools(OpenFdaClient openFdaClient) {
        this.openFdaClient = openFdaClient;
    }

    @Tool(name = "getDrugLabel",
            description = "Get the official FDA drug label for a drug by brand or generic name "
                    + "(e.g. 'Advil' or 'ibuprofen'). Returns the product's brandName, genericName and "
                    + "manufacturerName, plus label sections: boxedWarning, warningsAndCautions, warnings, "
                    + "contraindications, adverseReactions, dosageAndAdministration, drugInteractions. "
                    + "Check that brandName/genericName match the drug that was asked about. "
                    + "If found is false, the drug was not found in openFDA.")
    public DrugLabelResult getDrugLabel(
            @ToolParam(description = "Brand or generic drug name, e.g. 'Advil' or 'ibuprofen'") String drugName) {
        try {
            return openFdaClient.getDrugLabel(drugName)
                    .map(label -> new DrugLabelResult(true, "Label found", label))
                    .orElseGet(() -> new DrugLabelResult(false,
                            "No FDA label found for '" + drugName + "'. Check the spelling or try the generic name.",
                            null));
        } catch (Exception e) {
            // Return the failure to the AI instead of crashing, so it can tell the user or flag for review.
            return new DrugLabelResult(false, "openFDA request failed: " + e.getMessage(), null);
        }
    }

    /** What the AI receives back from the tool. */
    public record DrugLabelResult(boolean found, String message, DrugLabel label) {
    }
}
