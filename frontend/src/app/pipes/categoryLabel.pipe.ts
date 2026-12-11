import { Pipe, PipeTransform } from '@angular/core';
import { Category } from '../models/enums';

const LABELS: Record<string, string> = {
  TSHIRT: 'Camiseta',
  SHIRT: 'Camisa',
  POLO: 'Polo',
  BLOUSE: 'Blusa',
  SWEATER: 'Suéter',
  HOODIE: 'Sudadera',
  JACKET: 'Chaqueta',
  COAT: 'Abrigo',
  PANTS: 'Pantalón',
  JEANS: 'Jeans',
  SHORTS: 'Short',
  SKIRT: 'Falda',
  DRESS: 'Vestido',
  SHOES: 'Zapatos',
  SNEAKERS: 'Zapatillas',
  BOOTS: 'Botas',
  SANDALS: 'Sandalias',
  HAT: 'Gorro',
  SCARF: 'Bufanda',
  BELT: 'Cinturón',
  BAG: 'Bolso',
  ACCESSORY: 'Accesorio',
  OTHER: 'Prenda',
};

@Pipe({ name: 'categoryLabel', standalone: true })
export class CategoryLabelPipe implements PipeTransform {
  transform(category?: Category | string): string {
    return LABELS[category ?? 'OTHER'] ?? 'Prenda';
  }
}
