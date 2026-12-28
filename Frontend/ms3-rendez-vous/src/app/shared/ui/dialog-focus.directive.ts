import { AfterViewInit, Directive, ElementRef, HostListener, OnDestroy, inject, output } from '@angular/core';

let openDialogs = 0;
let previousOverflow = '';

@Directive({ selector: '[mcDialogFocus]' })
export class DialogFocusDirective implements AfterViewInit, OnDestroy {
  private readonly element = inject<ElementRef<HTMLElement>>(ElementRef).nativeElement;
  private readonly previousFocus = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  readonly dialogDismiss = output<void>();

  ngAfterViewInit(): void {
    if (openDialogs++ === 0) {
      previousOverflow = document.body.style.overflow;
      document.body.style.overflow = 'hidden';
    }
    queueMicrotask(() => {
      if (this.element.isConnected) (this.element.querySelector<HTMLElement>('[data-dialog-focus]') ?? this.focusable()[0])?.focus();
    });
  }
  private focusable(): HTMLElement[] {
    return Array.from(this.element.querySelectorAll<HTMLElement>(
      'button:not([disabled]), a[href], input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'
    )).filter(el => !el.closest('[hidden], [inert]'));
  }
  @HostListener('keydown', ['$event'])
  onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault(); event.stopPropagation(); this.dialogDismiss.emit(); return;
    }
    if (event.key !== 'Tab') return;
    const elements = this.focusable();
    if (!elements.length) { event.preventDefault(); this.element.focus(); return; }
    const first = elements[0], last = elements[elements.length - 1];
    if (event.shiftKey && (document.activeElement === first || !this.element.contains(document.activeElement))) {
      event.preventDefault(); last.focus();
    } else if (!event.shiftKey && (document.activeElement === last || !this.element.contains(document.activeElement))) {
      event.preventDefault(); first.focus();
    }
  }
  ngOnDestroy(): void {
    if (--openDialogs === 0) document.body.style.overflow = previousOverflow;
    if (this.previousFocus?.isConnected) this.previousFocus.focus();
  }
}
