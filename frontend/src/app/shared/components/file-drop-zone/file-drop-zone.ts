import { Component, input, output, signal } from '@angular/core';

/** Lets the user pick files by clicking or by dragging them onto the zone. */
@Component({
  selector: 'app-file-drop-zone',
  templateUrl: './file-drop-zone.html',
  styleUrl: './file-drop-zone.css',
})
export class FileDropZone {
  /** Comma-separated MIME types, e.g. `image/jpeg,image/png`. */
  readonly accept = input.required<string>();
  readonly maxBytes = input.required<number>();
  readonly multiple = input(false);
  readonly label = input('Drag & drop or click to upload');
  readonly hint = input('');
  readonly compact = input(false);
  readonly invalid = input(false);
  readonly filesSelected = output<File[]>();

  protected readonly dragging = signal(false);
  protected readonly error = signal<string | null>(null);

  protected onDragOver(event: DragEvent): void {
    // Without preventDefault the browser opens the dropped file instead of handing it to us.
    event.preventDefault();
    this.dragging.set(true);
  }

  protected onDragLeave(event: DragEvent): void {
    const zone = event.currentTarget as HTMLElement;
    if (!zone.contains(event.relatedTarget as Node | null)) {
      this.dragging.set(false);
    }
  }

  protected onDrop(event: DragEvent): void {
    event.preventDefault();
    this.dragging.set(false);
    this.take(event.dataTransfer?.files);
  }

  protected onSelect(event: Event): void {
    const fileInput = event.target as HTMLInputElement;
    this.take(fileInput.files);
    fileInput.value = '';
  }

  private take(list: FileList | null | undefined): void {
    const picked = Array.from(list ?? []).slice(0, this.multiple() ? undefined : 1);
    if (!picked.length) {
      return;
    }
    const supported = picked.filter((file) => this.isAccepted(file));
    const accepted = supported.filter((file) => file.size <= this.maxBytes());

    if (supported.length < picked.length) {
      this.error.set('Some files were skipped because their format is not supported.');
    } else if (accepted.length < supported.length) {
      this.error.set(`Files must be smaller than ${this.maxBytes() / 1024 / 1024} MB.`);
    } else {
      this.error.set(null);
    }
    if (accepted.length) {
      this.filesSelected.emit(accepted);
    }
  }

  private isAccepted(file: File): boolean {
    return this.accept()
      .split(',')
      .some((type) => file.type === type.trim());
  }
}
