package com.chestersolution.health.api.service;

import com.chestersolution.health.api.model.AssistantAnswer.Citation;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Checks that every citation quote really appears, word for word, in the label section it names.
 * It calls the same getDrugLabel MCP tool directly (no AI involved), so a made-up or
 * mislabeled quote is caught by code, not by trusting the model.
 */
@Service
public class CitationVerifier {

    private static final Logger log = LoggerFactory.getLogger(CitationVerifier.class);

    private final List<McpSyncClient> mcpClients;

    public CitationVerifier(List<McpSyncClient> mcpClients) {
        this.mcpClients = mcpClients;
    }

    /** Returns one true/false per citation, in the same order. */
    public List<Boolean> verify(List<Citation> citations) {
        if (citations == null || citations.isEmpty()) {
            return List.of();
        }
        Map<String, Map<String, Object>> labelsByDrug = new HashMap<>();
        List<Boolean> results = new ArrayList<>();

        for (Citation c : citations) {
            Map<String, Object> label = labelsByDrug.computeIfAbsent(
                    c.drugName() == null ? "" : c.drugName().toLowerCase(Locale.ROOT),
                    name -> fetchLabel(c.drugName()));
            Object sectionText = label.get(c.section());
            boolean ok = sectionText instanceof String text
                    && c.quote() != null
                    && normalize(text).contains(normalize(c.quote()));
            if (!ok) {
                log.warn("Unverified citation: drug={} section={} quote={}", c.drugName(), c.section(), c.quote());
            }
            results.add(ok);
        }
        return results;
    }

    /** Calls getDrugLabel through MCP and returns the "label" object as a map (empty if not found). */
    @SuppressWarnings("unchecked")
    private Map<String, Object> fetchLabel(String drugName) {
        if (drugName == null || drugName.isBlank() || mcpClients.isEmpty()) {
            return Map.of();
        }
        try {
            McpSchema.CallToolResult result = mcpClients.get(0).callTool(
                    new McpSchema.CallToolRequest("getDrugLabel", Map.of("drugName", drugName)));

            for (McpSchema.Content content : result.content()) {
                if (content instanceof McpSchema.TextContent text) {
                    Map<String, Object> body = JsonParserFactory.getJsonParser().parseMap(text.text());
                    Object label = body.get("label");
                    return label instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
                }
            }
        } catch (Exception e) {
            log.warn("Could not fetch label for citation check: {}", drugName, e);
        }
        return Map.of();
    }

    /** Ignore case, extra spaces, invisible characters and curly quotes when comparing. */
    static String normalize(String s) {
        return s.replace("​", "")
                .replace('’', '\'').replace('‘', '\'')
                .replace('“', '"').replace('”', '"')
                .replaceAll("\\s+", " ")
                .trim()
                .toLowerCase(Locale.ROOT);
    }
}
