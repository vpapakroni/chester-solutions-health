package com.chestersolution.health.mcpserver.model;

/**
 * The parts of an FDA drug label that ChesterSolutionHealth uses as citations.
 * Any field can be null when the label does not include that section.
 */
public record DrugLabel(
        String drugName,
        String warnings,
        String adverseReactions,
        String dosageAndAdministration,
        String drugInteractions,
        String boxedWarning,
        String warningsAndCautions,
        String contraindications
        ) {
}

