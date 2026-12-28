import { Component, input } from '@angular/core';

const paths: Record<string, string> = {
  grid: 'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
  calendar: 'M4 6h16v15H4z M4 10h16 M8 3v5 M16 3v5',
  clock: 'M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20z M12 6v6l4 2',
  doctor: 'M8 3a4 4 0 1 0 8 0 M5 21v-3a7 7 0 0 1 14 0v3 M8 14l4 4 4-4',
  pulse: 'M2 12h5l3-8 4 16 3-8h5',
  plus: 'M12 5v14 M5 12h14',
  left: 'M15 5l-7 7 7 7',
  right: 'M9 5l7 7-7 7',
  down: 'M6 9l6 6 6-6',
  check: 'M4 12l5 5L20 6',
  close: 'M6 6l12 12 M18 6L6 18',
  video: 'M3 6h13v12H3z M16 10l5-3v10l-5-3',
  location: 'M19 10c0 5-7 12-7 12S5 15 5 10a7 7 0 1 1 14 0z M12 12a2 2 0 1 0 0-4 2 2 0 0 0 0 4z',
  spark: 'M12 2l2.5 7.5L22 12l-7.5 2.5L12 22l-2.5-7.5L2 12l7.5-2.5z',
  layers: 'M12 3l9 5-9 5-9-5z M3 12l9 5 9-5 M3 16l9 5 9-5',
  refresh: 'M20 8a8 8 0 0 0-14-2L3 9 M3 4v5h5 M4 16a8 8 0 0 0 14 2l3-3 M21 20v-5h-5',
  list: 'M8 6h13 M8 12h13 M8 18h13 M3 6h1 M3 12h1 M3 18h1',
  mail: 'M3 5h18v14H3z M3 6l9 7 9-7',
  bell: 'M18 8a6 6 0 0 0-12 0c0 7-3 8-3 10h18c0-2-3-3-3-10 M9 21h6',
  camera: 'M3 7h12v10H3z M15 10l6-3v10l-6-3',
  clipboard: 'M8 5H5v16h14V5h-3 M9 3h6v4H9z M8 12h8 M8 16h6',
  arrow: 'M4 12h15 M13 6l6 6-6 6',
  search: 'M10 17a7 7 0 1 0 0-14 7 7 0 0 0 0 14z M15 15l6 6',
  shield: 'M12 2l8 4v6c0 5-4 8-8 10-4-2-8-5-8-10V6z M8 12l3 3 5-6',
  mic: 'M9 5a3 3 0 0 1 6 0v7a3 3 0 0 1-6 0z M5 11a7 7 0 0 0 14 0 M12 18v4 M8 22h8',
};

@Component({
  selector: 'mc-icon',
  template: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path [attr.d]="path()"/></svg>',
  styles: [':host{display:inline-flex;width:1.2em;height:1.2em;flex-shrink:0}svg{width:100%;height:100%}'],
})
export class Icon {
  name = input.required<string>();
  path = () => paths[this.name()] ?? '';
}
