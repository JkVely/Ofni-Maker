import { SlotLabelPipe } from './slotLabel.pipe';

describe('SlotLabelPipe', () => {
  const pipe = new SlotLabelPipe();

  it('traduce un slot conocido al espanol', () => {
    expect(pipe.transform('TOP')).toBe('Parte de arriba');
    expect(pipe.transform('FOOTWEAR')).toBe('Calzado');
  });

  it('usa "Prenda" cuando el slot es desconocido o vacio', () => {
    expect(pipe.transform('XXX')).toBe('Prenda');
    expect(pipe.transform(undefined)).toBe('Prenda');
  });
});
