package com.chestersolution.health.mcpserver.client;

import com.chestersolution.health.mcpserver.model.DrugLabel;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

/**
 * Calls the openFDA drug label endpoint: https://api.fda.gov/drug/label.json
 */
@Service
public class OpenFdaClient {

    private final RestClient restClient;
    private final String apiKey;

    public OpenFdaClient(@Value("${openfda.api-key:}") String apiKey) {
        this.restClient = RestClient.builder().baseUrl("https://api.fda.gov").build();
        this.apiKey = apiKey == null ? "" : apiKey;
    }

    /**
     * Looks up a drug by brand name or generic name (e.g. "advil" or "ibuprofen").
     * Returns Optional.empty() when the name is blank or openFDA has no match.
     */
    public Optional<DrugLabel> getDrugLabel(String drugName) {
        if (drugName == null || drugName.isBlank()) {
            return Optional.empty();
        }
        String name = drugName.trim().replace("\"", "");
        // A space between terms means OR in openFDA search syntax.
        String search = "openfda.brand_name:\"" + name + "\" openfda.generic_name:\"" + name + "\"";

        try {
            LabelResponse response = restClient.get()
                    .uri(uri -> {
                        uri.path("/drug/label.json")
                                .queryParam("search", "{search}")
                                .queryParam("limit", 1);
                        if (!apiKey.isBlank()) {
                            uri.queryParam("api_key", "{key}");
                            return uri.build(search, apiKey);
                        }
                        return uri.build(search);
                    })
                    .retrieve()
                    .body(LabelResponse.class);

            if (response == null || response.results() == null || response.results().isEmpty()) {
                return Optional.empty();
            }
            LabelResult r = response.results().get(0);
            return Optional.of(new DrugLabel(
                    name,
                    join(r.warnings()),
                    join(r.adverseReactions()),
                    join(r.dosageAndAdministration()),
                    join(r.drugInteractions()),
                    join(r.boxedWarning()),
                    join(r.warningsAndCautions()),
                    join(r.contraindications())));
        } catch (HttpClientErrorException.NotFound e) {
            // openFDA answers 404 when nothing matches the search.
            return Optional.empty();
        }
    }

    private static String join(List<String> parts) {
        return (parts == null || parts.isEmpty()) ? null : String.join("\n", parts);
    }

    // Shapes of the openFDA JSON we care about. Label sections come back as arrays of strings.
    @JsonIgnoreProperties(ignoreUnknown = true)
    record LabelResponse(List<LabelResult> results) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record LabelResult(
            @JsonProperty("warnings") List<String> warnings,
            @JsonProperty("adverse_reactions") List<String> adverseReactions,
            @JsonProperty("dosage_and_administration") List<String> dosageAndAdministration,
            @JsonProperty("drug_interactions") List<String> drugInteractions,
            @JsonProperty("boxed_warning") List<String> boxedWarning,
            @JsonProperty("warnings_and_cautions") List<String> warningsAndCautions,
            @JsonProperty("contraindications") List<String> contraindications) {
    }
}
