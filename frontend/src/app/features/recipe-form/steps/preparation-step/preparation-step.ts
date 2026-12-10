import { Component, input } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';

import { FileDropZone } from '../../../../shared/components/file-drop-zone/file-drop-zone';
import { FilePreview } from '../../../../shared/components/file-preview/file-preview';
import {
  IMAGE_TYPES,
  LONG_TEXT_MAX_LENGTH,
  MAX_IMAGE_BYTES,
  MAX_MINUTES,
  MAX_STEP_PHOTOS,
  OPTIONAL_DURATION_TYPES,
  PreparationStepGroup,
  RecipeForm,
  SHORT_TEXT_MAX_LENGTH,
  createPreparationStep,
  fieldError,
} from '../../recipe-form';
import { CatalogOption } from '../../recipe-form.models';

@Component({
  selector: 'app-preparation-step',
  imports: [ReactiveFormsModule, FileDropZone, FilePreview],
  templateUrl: './preparation-step.html',
  styleUrls: ['../../recipe-form-fields.css', './preparation-step.css'],
})
export class PreparationStep {
  readonly steps = input.required<RecipeForm['controls']['steps']>();
  readonly preparationTypes = input.required<CatalogOption[]>();

  protected readonly error = fieldError;
  protected readonly imageTypes = IMAGE_TYPES;
  protected readonly maxImageBytes = MAX_IMAGE_BYTES;
  protected readonly maxMinutes = MAX_MINUTES;
  protected readonly textMaxLength = SHORT_TEXT_MAX_LENGTH;
  protected readonly instructionsMaxLength = LONG_TEXT_MAX_LENGTH;
  protected readonly maxStepPhotos = MAX_STEP_PHOTOS;

  protected isDurationOptional(step: PreparationStepGroup): boolean {
    return OPTIONAL_DURATION_TYPES.includes(step.controls.preparationType.value);
  }

  protected durationError(step: PreparationStepGroup): string | null {
    const duration = step.controls.durationMinutes;
    if (duration.touched && step.hasError('durationRequired')) {
      return 'Duration is required for this preparation type.';
    }
    return this.error(duration);
  }

  protected add(): void {
    this.steps().push(createPreparationStep());
  }

  protected remove(index: number): void {
    this.steps().removeAt(index);
  }

  protected move(index: number, offset: -1 | 1): void {
    const step = this.steps().at(index);
    this.steps().removeAt(index, { emitEvent: false });
    this.steps().insert(index + offset, step);
  }

  protected addPhotos(step: PreparationStepGroup, files: File[]): void {
    const photos = step.controls.photos;
    photos.setValue([...photos.value, ...files].slice(0, MAX_STEP_PHOTOS));
  }

  protected removePhoto(step: PreparationStepGroup, index: number): void {
    const photos = step.controls.photos;
    photos.setValue(photos.value.filter((_, position) => position !== index));
  }
}
