import { SectionLabelPipe } from './section-label.pipe';

describe('SectionLabelPipe', () => {
  const pipe = new SectionLabelPipe();

  it('turns camelCase label sections into readable labels', () => {
    expect(pipe.transform('warningsAndCautions')).toBe('Warnings and cautions');
    expect(pipe.transform('boxedWarning')).toBe('Boxed warning');
  });

  it('handles a missing section', () => {
    expect(pipe.transform(undefined)).toBe('Unknown section');
  });
});
