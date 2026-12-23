import { Component, computed, effect, input } from '@angular/core';

import { recipeImageUrl } from '../../recipe-image-url';

/** A file chosen in the browser, or the path of a file already stored on the server. */
export type MediaSource = File | string;

const VIDEO_PATH = /\.(mp4|webm|mov)$/i;

/** Shows an image or a video, either a local file before it is uploaded or one already stored on the server. */
@Component({
  selector: 'app-file-preview',
  templateUrl: './file-preview.html',
  styleUrl: './file-preview.css',
})
export class FilePreview {
  readonly file = input.required<MediaSource>();
  readonly showControls = input(false);

  protected readonly isVideo = computed(() => {
    const file = this.file();
    return typeof file === 'string' ? VIDEO_PATH.test(file) : file.type.startsWith('video/');
  });
  protected readonly url = computed(() => {
    const file = this.file();
    return typeof file === 'string' ? recipeImageUrl(file) : URL.createObjectURL(file);
  });

  constructor() {
    // Object URLs keep the file in memory until they are revoked.
    effect((onCleanup) => {
      const url = this.url();
      if (url.startsWith('blob:')) {
        onCleanup(() => URL.revokeObjectURL(url));
      }
    });
  }
}
