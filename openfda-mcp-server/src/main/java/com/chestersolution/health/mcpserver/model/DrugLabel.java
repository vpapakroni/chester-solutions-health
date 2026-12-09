package com.chestersolution.health.mcpserver.model;

/**
 * The parts of an FDA drug label that ChesterSolutionHealth uses as citations.
 * Any field can be null when the label does not include that section.
 *
 * Prescription labels usually use boxedWarning + warningsAndCautions;
 * over-the-counter (Drug Facts) labels usually use warnings.
 */
public record DrugLabel(
        String drugName,          // what the user asked for
        String brandName,         // product the label is actually for, e.g. "Advil"
        String genericName,       // active ingredient(s), e.g. "IBUPROFEN"
        String manufacturerName,
        String boxedWarning,
        String warningsAndCautions,
        String warnings,
        String contraindications,
        String adverseReactions,
        String dosageAndAdministration,
        String drugInteractions) {
}
