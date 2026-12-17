import { Pipe, PipeTransform } from '@angular/core';

/** Turns "warningsAndCautions" into "Warnings and cautions". */
@Pipe({ name: 'sectionLabel' })
export class SectionLabelPipe implements PipeTransform {
  transform(section: string | null | undefined): string {
    if (!section) return 'Unknown section';
    const words = section.replace(/([A-Z])/g, ' $1').toLowerCase().trim();
    return words.charAt(0).toUpperCase() + words.slice(1);
  }
}
