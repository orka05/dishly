import { Component, computed, effect, input } from '@angular/core';

/** Shows a local image or video file before it is uploaded. */
@Component({
  selector: 'app-file-preview',
  templateUrl: './file-preview.html',
  styleUrl: './file-preview.css',
})
export class FilePreview {
  readonly file = input.required<File>();
  readonly showControls = input(false);

  protected readonly isVideo = computed(() => this.file().type.startsWith('video/'));
  protected readonly url = computed(() => URL.createObjectURL(this.file()));

  constructor() {
    // Object URLs keep the file in memory until they are revoked.
    effect((onCleanup) => {
      const url = this.url();
      onCleanup(() => URL.revokeObjectURL(url));
    });
  }
}
