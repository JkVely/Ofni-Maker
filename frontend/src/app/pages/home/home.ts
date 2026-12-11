import { CommonModule, registerLocaleData } from '@angular/common';
import localeEs from '@angular/common/locales/es';
import { Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { AppStateService } from '../../services/app-state.service';
import { ClothService } from '../../services/cloth.service';
import { OutfitService } from '../../services/outfit.service';
import { PersonalPhotoService } from '../../services/personalPhoto.service';
import { WeatherService } from '../../services/weather.service';
import { ImageStatus } from '../../models/auth.model';
import { Outfit } from '../../models/outfit.model';
import { CategoryLabelPipe } from '../../pipes/categoryLabel.pipe';
import { resolveImageUrl } from '../../utils/image-url';

registerLocaleData(localeEs);

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, CategoryLabelPipe],
  templateUrl: 'home.html',
})
export class HomePage implements OnInit {
  loading = false;
  busy = false;
  generatingImage = false;
  tryingOn = false;
  error = '';
  notice = '';
  occasion = 'CASUAL';
  styleReference = 'editorial japonés, luz natural y fondo neutro';
  garmentCount = 0;
  currentOutfit?: Outfit;
  imageStatus?: ImageStatus;
  tryOnImageUrl?: string;
  tryOnPreview?: string;
  readonly occasions = [
    { id: 'CASUAL', label: 'Diario' }, { id: 'WORK', label: 'Trabajo' }, { id: 'FORMAL', label: 'Formal' },
    { id: 'SPORT', label: 'Deporte' }, { id: 'PARTY', label: 'Celebración' }, { id: 'TRAVEL', label: 'Viaje' },
  ];

  constructor(
    readonly auth: AuthService,
    readonly state: AppStateService,
    private readonly cloths: ClothService,
    private readonly outfits: OutfitService,
    private readonly photo: PersonalPhotoService,
    private readonly weather: WeatherService,
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.error = '';
    this.cloths.list().subscribe({
      next: page => { this.garmentCount = page.totalElements; this.state.setGarmentCount(page.totalElements); },
      error: err => this.error = this.message(err, 'No pudimos cargar tus prendas.'),
    });
    this.outfits.list().subscribe({
      next: page => {
        this.state.setOutfitCount(page.totalElements);
        if (page.content.length) {
          this.currentOutfit = page.content[0];
        }
        this.loading = false;
      },
      error: err => { this.loading = false; this.error = this.message(err, 'No pudimos cargar tus combinaciones.'); },
    });
    this.outfits.imageStatus().subscribe({ next: status => this.imageStatus = status, error: () => this.imageStatus = undefined });
  }

  get weatherValue() {
    return this.state.weather$.value;
  }

  refreshWeather(): void {
    if (!navigator.geolocation) {
      return;
    }
    navigator.geolocation.getCurrentPosition(
      position => this.weather.byCoords(position.coords.latitude, position.coords.longitude)
        .subscribe({ next: value => this.state.setWeather(value), error: () => this.notice = 'No se pudo consultar el clima de tu ubicación.' }),
      () => this.notice = 'Activa la ubicación para recomendarte ropa según el clima.',
      { timeout: 7000 },
    );
  }

  generateOutfit(): void {
    this.busy = true;
    this.error = '';
    this.notice = '';
    const send = (lat?: number, lon?: number) => this.outfits.generate(this.occasion, lat, lon).subscribe({
      next: outfit => { this.currentOutfit = outfit; this.busy = false; this.notice = 'Combinación creada y guardada en tus looks.'; this.refreshCount(); },
      error: err => { this.busy = false; this.error = this.message(err, 'No encontramos una combinación. Añade prendas de arriba, abajo y calzado.'); },
    });
    if (navigator.geolocation) {
      navigator.geolocation.getCurrentPosition(p => send(p.coords.latitude, p.coords.longitude), () => send(), { timeout: 5000 });
    } else {
      send();
    }
  }

  generateImage(outfit: Outfit): void {
    this.generatingImage = true;
    this.error = '';
    this.outfits.generateImage(outfit.id, this.styleReference).subscribe({
      next: result => { this.generatingImage = false; this.notice = String(result['message'] || 'La solicitud de imagen quedó en cola.'); },
      error: err => { this.generatingImage = false; this.error = this.message(err, 'No fue posible solicitar la imagen. Comprueba que ComfyUI esté disponible.'); },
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
    this.tryingOn = true;
    this.releasePreview();
    this.tryOnPreview = URL.createObjectURL(file);
    this.photo.upload(file).subscribe({
      next: result => {
        this.notice = 'Generando la prueba virtual…';
        this.outfits.tryOn(result.imageUrl, outfit.id).subscribe({
          next: res => { this.tryingOn = false; this.tryOnImageUrl = resolveImageUrl(result.imageUrl); this.notice = res.message || 'Prueba virtual en cola.'; },
          error: err => { this.tryingOn = false; this.notice = ''; this.error = this.message(err, 'No fue posible generar la prueba. Comprueba que ComfyUI esté disponible.'); },
        });
      },
      error: err => { this.tryingOn = false; this.notice = ''; this.releasePreview(); this.error = this.message(err, 'No pudimos subir tu foto. Inténtalo de nuevo.'); },
    });
    input.value = '';
  }

  itemImage(item: { processedImageUrl?: string; originalImageUrl?: string }): string | undefined {
    return resolveImageUrl(item.processedImageUrl ?? item.originalImageUrl);
  }

  onImageError(event: Event): void {
    (event.target as HTMLImageElement).style.display = 'none';
  }

  private refreshCount(): void {
    this.outfits.list().subscribe({ next: page => this.state.setOutfitCount(page.totalElements) });
  }

  private releasePreview(): void {
    if (this.tryOnPreview) {
      URL.revokeObjectURL(this.tryOnPreview);
      this.tryOnPreview = undefined;
    }
  }

  private message(err: unknown, fallback: string): string {
    const e = err as { error?: { detail?: string; message?: string } };
    return e?.error?.detail ?? e?.error?.message ?? fallback;
  }
}
