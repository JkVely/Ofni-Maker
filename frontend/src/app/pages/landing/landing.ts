import { CommonModule } from '@angular/common';
import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [CommonModule, RouterLink],
  templateUrl: './landing.html',
  styleUrl: './landing.css',
})
export class LandingPage {
  readonly repoUrl = 'https://github.com/JkVely/Ofni-Maker';

  readonly features = [
    {
      index: '01',
      title: 'Armario digital',
      body: 'Fotografía cada prenda y queda ordenada por categoría, color y material. Tu ropa, visible de un vistazo.',
      shot: 'mockups/closet-desktop.png',
      alt: 'Pantalla del armario de OFNI con las prendas en una cuadrícula',
    },
    {
      index: '02',
      title: 'Outfits con IA local',
      body: 'Combina prendas y recibe ideas de atuendos pensadas por un modelo que corre en tu propia máquina.',
      shot: 'mockups/outfits-desktop.png',
      alt: 'Pantalla de outfits de OFNI con combinaciones guardadas',
    },
    {
      index: '03',
      title: 'Clima del día',
      body: 'OFNI mira el clima de tu ciudad y ajusta las sugerencias para que salgas cómoda y lista.',
      shot: 'mockups/home-desktop.png',
      alt: 'Pantalla de inicio de OFNI con el clima del día',
    },
    {
      index: '04',
      title: 'Probador virtual',
      body: 'Sube una foto tuya y mira cómo te quedaría una prenda antes de decidir, sin salir de la app.',
      shot: 'mockups/login-desktop.png',
      alt: 'Pantalla de acceso de OFNI, puerta al probador virtual',
    },
  ];

  readonly stack = [
    { name: 'Angular 19', role: 'Frontend standalone con Tailwind' },
    { name: 'Spring Boot', role: 'API REST en Java' },
    { name: 'ONNX', role: 'Clasificación de prendas' },
    { name: 'Ollama', role: 'Ideas de outfits en local' },
    { name: 'ComfyUI', role: 'Probador virtual con imágenes' },
  ];
}
