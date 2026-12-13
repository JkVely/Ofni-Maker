import { CommonModule } from '@angular/common';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AppStateService } from '../../services/app-state.service';
import { AuthService } from '../../services/auth.service';
import { OutfitService } from '../../services/outfit.service';
import { PersonalPhotoService } from '../../services/personalPhoto.service';
import { ImageStatus } from '../../models/auth.model';
import { Outfit } from '../../models/outfit.model';
import { CategoryLabelPipe } from '../../pipes/categoryLabel.pipe';
import { resolveImageUrl } from '../../utils/image-url';

@Component({
  selector: 'app-outfits',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, CategoryLabelPipe],
  templateUrl: 'outfits.html',
})
export class OutfitsPage implements OnInit {
  outfits: Outfit[] = [];
  loading = false;
  loaded = false;
  loadError = false;
  busy = false;
  generatingImageId?: number;
  tryOnOutfitId?: number;
  tryOnResultUrl?: string;
  error = '';
  notice = '';
  occasion = 'CASUAL';
  styleReference = 'editorial japonés, luz natural y fondo neutro';
  imageStatus?: ImageStatus;
  readonly occasions = [
    { id: 'CASUAL', label: 'Diario' }, { id: 'WORK', label: 'Trabajo' }, { id: 'FORMAL', label: 'Formal' },
    { id: 'SPORT', label: 'Deporte' }, { id: 'PARTY', label: 'Celebración' }, { id: 'TRAVEL', label: 'Viaje' },
  ];

  constructor(
    readonly auth: AuthService,
    private readonly state: AppStateService,
    private readonly outfitsApi: OutfitService,
    private readonly photo: PersonalPhotoService,
  ) {}

  ngOnInit(): void {
    this.load();
    this.outfitsApi.imageStatus().subscribe({ next: status => this.imageStatus = status, error: () => this.imageStatus = undefined });
  }

  load(): void {
    this.loading = true;
    this.loadError = false;
    this.outfitsApi.list().subscribe({
      next: page => { this.outfits = page.content; this.state.setOutfitCount(page.totalElements); this.loading = false; this.loaded = true; },
      error: () => { this.loading = false; this.loaded = true; this.loadError = true; },
    });
  }

  generate(): void {
    this.busy = true;
    this.error = '';
    this.notice = '';
    const send = (lat?: number, lon?: number) => this.outfitsApi.generate(this.occasion, lat, lon).subscribe({
      next: outfit => { this.outfits = [outfit, ...this.outfits.filter(o => o.id !== outfit.id)]; this.busy = false; this.notice = 'Combinación creada y guardada.'; this.state.setOutfitCount(this.outfits.length); },
      error: err => { this.busy = false; this.error = this.message(err, 'No encontramos una combinación. Añade prendas de arriba, abajo y calzado.'); },
    });
    if (navigator.geolocation) {
      navigator.geolocation.getCurrentPosition(p => send(p.coords.latitude, p.coords.longitude), () => send(), { timeout: 5000 });
    } else {
      send();
    }
  }

  remove(outfit: Outfit): void {
    this.outfitsApi.delete(outfit.id).subscribe({
      next: () => { this.outfits = this.outfits.filter(item => item.id !== outfit.id); this.state.setOutfitCount(this.outfits.length); this.notice = 'Combinación eliminada.'; },
      error: err => this.error = this.message(err, 'No pudimos eliminar la combinación.'),
    });
  }

  generateImage(outfit: Outfit): void {
    this.generatingImageId = outfit.id;
    this.error = '';
    this.outfitsApi.generateImage(outfit.id, this.styleReference).subscribe({
      next: result => { this.generatingImageId = undefined; this.notice = String(result['message'] || 'La solicitud de imagen quedó en cola.'); },
      error: err => { this.generatingImageId = undefined; this.error = this.message(err, 'No fue posible solicitar la imagen. Comprueba que ComfyUI esté disponible.'); },
    });
  }

  onTryOnPhoto(event: Event, outfit: Outfit): void {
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
    this.error = '';
    this.notice = 'Subiendo tu foto…';
    this.tryOnOutfitId = outfit.id;
    this.tryOnResultUrl = undefined;
    this.photo.upload(file).subscribe({
      next: result => {
        this.notice = 'Generando la prueba virtual…';
        this.outfitsApi.tryOn(result.imageUrl, outfit.id).subscribe({
          next: res => { this.tryOnOutfitId = undefined; this.tryOnResultUrl = resolveImageUrl(result.imageUrl); this.notice = res.message || 'Prueba virtual en cola.'; },
          error: err => { this.tryOnOutfitId = undefined; this.notice = ''; this.error = this.message(err, 'No fue posible generar la prueba. Comprueba que ComfyUI esté disponible.'); },
        });
      },
      error: err => { this.tryOnOutfitId = undefined; this.notice = ''; this.error = this.message(err, 'No pudimos subir tu foto. Inténtalo de nuevo.'); },
    });
    input.value = '';
  }

  itemImage(item: { processedImageUrl?: string; originalImageUrl?: string }): string | undefined {
    return resolveImageUrl(item.processedImageUrl ?? item.originalImageUrl);
  }

  onImageError(event: Event): void {
    (event.target as HTMLImageElement).style.display = 'none';
  }

  private message(err: unknown, fallback: string): string {
    const e = err as { error?: { detail?: string; message?: string } };
    return e?.error?.detail ?? e?.error?.message ?? fallback;
  }
}
