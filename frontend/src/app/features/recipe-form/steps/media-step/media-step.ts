import { Component, input } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';

import { FileDropZone } from '../../../../shared/components/file-drop-zone/file-drop-zone';
import { FilePreview } from '../../../../shared/components/file-preview/file-preview';
import {
  IMAGE_TYPES,
  LONG_TEXT_MAX_LENGTH,
  MAX_GALLERY_PHOTOS,
  MAX_IMAGE_BYTES,
  MAX_VIDEO_BYTES,
  RecipeForm,
  SHORT_TEXT_MAX_LENGTH,
  URL_MAX_LENGTH,
  VIDEO_TYPES,
  fieldError,
} from '../../recipe-form';

@Component({
  selector: 'app-media-step',
  imports: [ReactiveFormsModule, FileDropZone, FilePreview],
  templateUrl: './media-step.html',
  styleUrls: ['../../recipe-form-fields.css', './media-step.css'],
})
export class MediaStep {
  readonly group = input.required<RecipeForm['controls']['media']>();

  protected readonly error = fieldError;
  protected readonly imageTypes = IMAGE_TYPES;
  protected readonly videoTypes = VIDEO_TYPES;
  protected readonly maxImageBytes = MAX_IMAGE_BYTES;
  protected readonly maxVideoBytes = MAX_VIDEO_BYTES;
  protected readonly textMaxLength = SHORT_TEXT_MAX_LENGTH;
  protected readonly storyMaxLength = LONG_TEXT_MAX_LENGTH;
  protected readonly urlMaxLength = URL_MAX_LENGTH;
  protected readonly maxGalleryPhotos = MAX_GALLERY_PHOTOS;

  protected setCover([file]: File[]): void {
    const cover = this.group().controls.cover;
    cover.setValue(file);
    cover.markAsTouched();
  }

  protected removeCover(): void {
    const cover = this.group().controls.cover;
    cover.setValue(null);
    cover.markAsTouched();
  }

  protected addToGallery(files: File[]): void {
    const gallery = this.group().controls.gallery;
    gallery.setValue([...gallery.value, ...files].slice(0, MAX_GALLERY_PHOTOS));
  }

  protected removeFromGallery(index: number): void {
    const gallery = this.group().controls.gallery;
    gallery.setValue(gallery.value.filter((_, position) => position !== index));
  }
}
