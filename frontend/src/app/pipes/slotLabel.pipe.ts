import { Pipe, PipeTransform } from '@angular/core';
import { Slot } from '../models/enums';

const LABELS: Record<string, string> = {
  FOOTWEAR: 'Calzado',
  BOTTOM: 'Parte de abajo',
  TOP: 'Parte de arriba',
  OUTERWEAR: 'Abrigo',
  HEAD: 'Cabeza',
  ACCESSORY: 'Accesorio',
};

@Pipe({ name: 'slotLabel', standalone: true })
export class SlotLabelPipe implements PipeTransform {
  transform(slot?: Slot | string): string {
    return LABELS[slot ?? ''] ?? 'Prenda';
  }
}
