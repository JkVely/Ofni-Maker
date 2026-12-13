import { CategoryLabelPipe } from './categoryLabel.pipe';

describe('CategoryLabelPipe', () => {
  const pipe = new CategoryLabelPipe();

  it('traduce una categoria conocida al espanol', () => {
    expect(pipe.transform('TSHIRT')).toBe('Camiseta');
    expect(pipe.transform('JEANS')).toBe('Jeans');
  });

  it('usa "Prenda" cuando la categoria es desconocida o vacia', () => {
    expect(pipe.transform('XXX')).toBe('Prenda');
    expect(pipe.transform(undefined)).toBe('Prenda');
  });
});
