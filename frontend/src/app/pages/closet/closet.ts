import { CommonModule } from '@angular/common';
import { Component, ElementRef, OnInit, ViewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { AppStateService } from '../../services/app-state.service';
import { AuthService } from '../../services/auth.service';
import { ClothService } from '../../services/cloth.service';
import { OutfitService } from '../../services/outfit.service';
import { Cloth, PageResult } from '../../models/cloth.model';
import { Category, slotForCategory } from '../../models/enums';
import { CategoryLabelPipe } from '../../pipes/categoryLabel.pipe';
import { SlotLabelPipe } from '../../pipes/slotLabel.pipe';
import { resolveImageUrl } from '../../utils/image-url';

type ClosetItem = Cloth & { preview?: string };

@Component({
  selector: 'app-closet',
  standalone: true,
  imports: [CommonModule, FormsModule, CategoryLabelPipe, SlotLabelPipe],
  templateUrl: 'closet.html',
})
export class ClosetPage implements OnInit {
  @ViewChild('galleryInput') galleryInput?: ElementRef<HTMLInputElement>;
  @ViewChild('cameraInput') cameraInput?: ElementRef<HTMLInputElement>;
  garments: ClosetItem[] = [];
  loading = false;
  uploading = false;
  error = '';
  notice = '';
  showAddPanel = false;
  activeFilter = 'ALL';
  search = '';
  page = 0;
  totalPages = 0;
  totalGarments = 0;
  selectedGarmentIds: number[] = [];
  manualOutfitName = 'Mi combinación';
  occasion = 'CASUAL';
  editingCategoryId?: number;
  savingCategoryId?: number;
  readonly categories = [
    { id: 'ALL', label: 'Todo' }, { id: 'TOP', label: 'Parte de arriba' }, { id: 'BOTTOM', label: 'Parte de abajo' },
    { id: 'FOOTWEAR', label: 'Calzado' }, { id: 'OUTERWEAR', label: 'Abrigo' }, { id: 'ACCESSORY', label: 'Accesorios' },
  ];
  readonly categoryOptions: { id: Category; label: string }[] = [
    { id: 'TSHIRT', label: 'Camiseta' }, { id: 'SHIRT', label: 'Camisa' }, { id: 'POLO', label: 'Polo' },
    { id: 'BLOUSE', label: 'Blusa' }, { id: 'SWEATER', label: 'Suéter' }, { id: 'HOODIE', label: 'Sudadera' },
    { id: 'JACKET', label: 'Chaqueta' }, { id: 'COAT', label: 'Abrigo' }, { id: 'PANTS', label: 'Pantalón' },
    { id: 'JEANS', label: 'Jeans' }, { id: 'SHORTS', label: 'Short' }, { id: 'SKIRT', label: 'Falda' },
    { id: 'DRESS', label: 'Vestido' }, { id: 'SHOES', label: 'Zapatos' }, { id: 'SNEAKERS', label: 'Zapatillas' },
    { id: 'BOOTS', label: 'Botas' }, { id: 'SANDALS', label: 'Sandalias' }, { id: 'HAT', label: 'Gorro' },
    { id: 'SCARF', label: 'Bufanda' }, { id: 'BELT', label: 'Cinturón' }, { id: 'BAG', label: 'Bolso' },
    { id: 'ACCESSORY', label: 'Accesorio' }, { id: 'OTHER', label: 'Prenda' },
  ];

  constructor(
    readonly auth: AuthService,
    private readonly state: AppStateService,
    private readonly cloths: ClothService,
    private readonly outfits: OutfitService,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
  ) {}

  ngOnInit(): void {
    if (this.route.snapshot.queryParamMap.get('add')) {
      this.showAddPanel = true;
      this.router.navigate([], { queryParams: {} });
    }
    this.load();
  }

  get filteredGarments(): ClosetItem[] {
    const term = this.search.toLowerCase();
    return this.garments.filter(item =>
      (this.activeFilter === 'ALL' || item.slot === this.activeFilter)
      && (!term || `${item.name} ${item.material ?? ''}`.toLowerCase().includes(term)));
  }

  load(nextPage = 0): void {
    this.loading = true;
    this.page = nextPage;
    this.cloths.list(nextPage).subscribe({
      next: result => { this.applyPage(result); this.loading = false; },
      error: err => { this.loading = false; this.error = this.message(err, 'No pudimos cargar tus prendas. Inténtalo de nuevo.'); },
    });
  }

  private applyPage(result: PageResult<Cloth>): void {
    const previews = new Map(this.garments.map(item => [item.id, item.preview]));
    this.garments = result.content.map(item => ({ ...item, preview: previews.get(item.id) }));
    this.page = result.number;
    this.totalPages = result.totalPages;
    this.totalGarments = result.totalElements;
    this.state.setGarmentCount(result.totalElements);
  }

  addGarment(source: 'camera' | 'gallery'): void {
    this.error = '';
    this.showAddPanel = true;
    setTimeout(() => source === 'camera' ? this.cameraInput?.nativeElement.click() : this.galleryInput?.nativeElement.click());
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) {
      return;
    }
    if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
      this.error = 'Usa una foto JPG, PNG o WEBP.';
      input.value = '';
      return;
    }
    if (file.size > 20 * 1024 * 1024) {
      this.error = 'La foto debe pesar menos de 20 MB.';
      input.value = '';
      return;
    }
    this.uploading = true;
    this.error = '';
    this.notice = 'La IA está identificando la prenda…';
    const preview = URL.createObjectURL(file);
    this.cloths.upload(file).subscribe({
      next: garment => {
        this.garments = [{ ...garment, preview }, ...this.garments];
        this.totalGarments++;
        this.state.setGarmentCount(this.totalGarments);
        this.uploading = false;
        this.showAddPanel = false;
        this.notice = `${garment.name || 'La prenda'} se añadió al armario.`;
        input.value = '';
      },
      error: err => { URL.revokeObjectURL(preview); this.uploading = false; this.notice = ''; this.error = this.message(err, 'No pudimos analizar la foto. Prueba con una imagen más clara.'); input.value = ''; },
    });
  }

  toggleFavorite(item: ClosetItem): void {
    const previous = !!item.favorite;
    item.favorite = !previous;
    this.cloths.update(item.id, { favorite: item.favorite }).subscribe({
      error: err => { item.favorite = previous; this.error = this.message(err, 'No pudimos actualizar el favorito.'); },
    });
  }

  startEditCategory(item: ClosetItem): void {
    this.error = '';
    this.editingCategoryId = this.editingCategoryId === item.id ? undefined : item.id;
  }

  cancelEditCategory(): void {
    this.editingCategoryId = undefined;
  }

  changeCategory(item: ClosetItem, category: Category): void {
    if (category === item.category) {
      this.editingCategoryId = undefined;
      return;
    }
    const previousCategory = item.category;
    const previousSlot = item.slot;
    const slot = slotForCategory(category);
    item.category = category;
    item.slot = slot;
    this.savingCategoryId = item.id;
    this.error = '';
    this.cloths.update(item.id, { category, slot }).subscribe({
      next: updated => {
        item.category = updated.category;
        item.slot = updated.slot;
        this.savingCategoryId = undefined;
        this.editingCategoryId = undefined;
        this.notice = 'Categoría actualizada.';
      },
      error: err => {
        item.category = previousCategory;
        item.slot = previousSlot;
        this.savingCategoryId = undefined;
        this.error = this.message(err, 'No pudimos actualizar la categoría.');
      },
    });
  }

  removeGarment(item: ClosetItem): void {
    if (!confirm(`¿Retirar "${item.name}" de tu armario?`)) {
      return;
    }
    this.cloths.delete(item.id).subscribe({
      next: () => {
        if (item.preview) {
          URL.revokeObjectURL(item.preview);
        }
        this.garments = this.garments.filter(entry => entry.id !== item.id);
        this.totalGarments = Math.max(0, this.totalGarments - 1);
        this.state.setGarmentCount(this.totalGarments);
        this.notice = 'Prenda retirada del armario.';
      },
      error: err => this.error = this.message(err, 'No pudimos retirar esta prenda.'),
    });
  }

  toggleSelection(item: Cloth): void {
    this.selectedGarmentIds = this.selectedGarmentIds.includes(item.id)
      ? this.selectedGarmentIds.filter(id => id !== item.id)
      : [...this.selectedGarmentIds, item.id];
  }

  createManualOutfit(): void {
    if (this.selectedGarmentIds.length < 3) {
      this.error = 'Selecciona al menos una prenda de arriba, otra de abajo y calzado.';
      return;
    }
    this.outfits.save(this.manualOutfitName.trim() || 'Mi combinación', this.occasion, this.selectedGarmentIds).subscribe({
      next: () => { this.selectedGarmentIds = []; this.notice = 'Look creado y guardado.'; this.refreshOutfitCount(); },
      error: err => this.error = this.message(err, 'No se pudo crear. Comprueba que incluya parte de arriba, parte de abajo y calzado.'),
    });
  }

  itemImage(item: ClosetItem): string | undefined {
    return resolveImageUrl(item.processedImageUrl ?? item.originalImageUrl) ?? item.preview;
  }

  onImageError(event: Event, item: ClosetItem): void {
    const img = event.target as HTMLImageElement;
    if (item.preview && img.src !== item.preview) {
      img.src = item.preview;
      return;
    }
    img.style.display = 'none';
  }

  private refreshOutfitCount(): void {
    this.outfits.list().subscribe({ next: page => this.state.setOutfitCount(page.totalElements) });
  }

  private message(err: unknown, fallback: string): string {
    const e = err as { error?: { detail?: string; message?: string } };
    return e?.error?.detail ?? e?.error?.message ?? fallback;
  }
}
