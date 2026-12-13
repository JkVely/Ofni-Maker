export type Category =
  | 'TSHIRT' | 'SHIRT' | 'POLO' | 'BLOUSE' | 'SWEATER' | 'HOODIE'
  | 'JACKET' | 'COAT' | 'PANTS' | 'JEANS' | 'SHORTS' | 'SKIRT'
  | 'DRESS' | 'SHOES' | 'SNEAKERS' | 'BOOTS' | 'SANDALS'
  | 'HAT' | 'SCARF' | 'BELT' | 'BAG' | 'ACCESSORY' | 'OTHER';

export type Slot = 'FOOTWEAR' | 'BOTTOM' | 'TOP' | 'OUTERWEAR' | 'HEAD' | 'ACCESSORY';

export function slotForCategory(category: Category): Slot {
  switch (category) {
    case 'TSHIRT': case 'SHIRT': case 'POLO': case 'BLOUSE': case 'SWEATER': case 'HOODIE': case 'DRESS':
      return 'TOP';
    case 'JACKET': case 'COAT':
      return 'OUTERWEAR';
    case 'PANTS': case 'JEANS': case 'SHORTS': case 'SKIRT':
      return 'BOTTOM';
    case 'SHOES': case 'SNEAKERS': case 'BOOTS': case 'SANDALS':
      return 'FOOTWEAR';
    case 'HAT':
      return 'HEAD';
    default:
      return 'ACCESSORY';
  }
}

export type Occasion =
  | 'CASUAL' | 'FORMAL' | 'SPORT' | 'WORK' | 'BEACH' | 'PARTY' | 'DATE' | 'TRAVEL';

export type Season = 'SPRING' | 'SUMMER' | 'AUTUMN' | 'WINTER' | 'ALL';
