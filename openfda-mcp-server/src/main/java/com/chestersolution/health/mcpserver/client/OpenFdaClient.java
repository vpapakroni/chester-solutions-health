package com.chestersolution.health.mcpserver.client;

import com.chestersolution.health.mcpserver.model.DrugLabel;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * Calls the openFDA drug label endpoint: https://api.fda.gov/drug/label.json
 *
 * A name like "Advil" matches many products (Advil, Advil PM, Advil Dual Action, ...),
 * so we fetch several candidates and pick the one whose brand or generic name matches
 * the request exactly, preferring single-ingredient products.
 */
@Service
public class OpenFdaClient {

    private static final int CANDIDATES = 20;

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
    @Cacheable(cacheNames = "drugLabels", key = "#drugName == null ? '' : #drugName.trim().toLowerCase()")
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
                                .queryParam("limit", CANDIDATES);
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
            return Optional.of(toDrugLabel(name, pickBestMatch(name, response.results())));
        } catch (HttpClientErrorException.NotFound e) {
            // openFDA answers 404 when nothing matches the search.
            return Optional.empty();
        }
    }

    /** Highest score wins; on a tie, keep openFDA's original order. */
    static LabelResult pickBestMatch(String name, List<LabelResult> results) {
        return IntStream.range(0, results.size())
                .boxed()
                .max(Comparator.<Integer>comparingInt(i -> score(name, results.get(i)))
                        .thenComparing(Comparator.<Integer>reverseOrder()))
                .map(results::get)
                .orElse(results.get(0));
    }

    /**
     *  +4  a brand name equals the request    ("Advil" == "ADVIL")
     *  +3  a generic name equals the request  ("ibuprofen" == "IBUPROFEN")
     *  +1  a brand name starts with the request
     *  +1  single-ingredient product (generic name has no "and" / comma)
     */
    static int score(String name, LabelResult r) {
        String q = norm(name);
        OpenFdaInfo info = r.openfda();
        if (info == null) {
            return 0;
        }
        int score = 0;
        List<String> brands = info.brandName() == null ? List.of() : info.brandName();
        List<String> generics = info.genericName() == null ? List.of() : info.genericName();

        if (brands.stream().anyMatch(b -> norm(b).equals(q))) score += 4;
        if (generics.stream().anyMatch(g -> norm(g).equals(q))) score += 3;
        if (brands.stream().anyMatch(b -> norm(b).startsWith(q))) score += 1;
        if (!generics.isEmpty() && generics.stream().noneMatch(g -> norm(g).contains(" and ") || g.contains(","))) {
            score += 1;
        }
        return score;
    }

    private static DrugLabel toDrugLabel(String requested, LabelResult r) {
        OpenFdaInfo info = r.openfda();
        return new DrugLabel(
                requested,
                info == null ? null : first(info.brandName()),
                info == null ? null : first(info.genericName()),
                info == null ? null : first(info.manufacturerName()),
                join(r.boxedWarning()),
                join(r.warningsAndCautions()),
                join(r.warnings()),
                join(r.contraindications()),
                join(r.adverseReactions()),
                join(r.dosageAndAdministration()),
                join(r.drugInteractions()));
    }

    private static String norm(String s) {
        return s == null ? "" : s.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    private static String first(List<String> values) {
        return (values == null || values.isEmpty()) ? null : values.get(0);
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
            @JsonProperty("openfda") OpenFdaInfo openfda,
            @JsonProperty("boxed_warning") List<String> boxedWarning,
            @JsonProperty("warnings_and_cautions") List<String> warningsAndCautions,
            @JsonProperty("warnings") List<String> warnings,
            @JsonProperty("contraindications") List<String> contraindications,
            @JsonProperty("adverse_reactions") List<String> adverseReactions,
            @JsonProperty("dosage_and_administration") List<String> dosageAndAdministration,
            @JsonProperty("drug_interactions") List<String> drugInteractions) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record OpenFdaInfo(
            @JsonProperty("brand_name") List<String> brandName,
            @JsonProperty("generic_name") List<String> genericName,
            @JsonProperty("manufacturer_name") List<String> manufacturerName) {
    }
}
