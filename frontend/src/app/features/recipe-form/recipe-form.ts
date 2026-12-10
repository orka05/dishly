import {
  AbstractControl,
  FormArray,
  FormControl,
  FormGroup,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';

import { IngredientOption } from './recipe-form.models';

export const IMAGE_TYPES = 'image/jpeg,image/png,image/webp';
export const VIDEO_TYPES = 'video/mp4,video/webm,video/quicktime';
export const MAX_IMAGE_BYTES = 5 * 1024 * 1024;
export const MAX_VIDEO_BYTES = 100 * 1024 * 1024;
export const MAX_MINUTES = 999;
export const MAX_SERVINGS = 99;
/** Limit for one-line texts: names, titles, notes and origin. */
export const SHORT_TEXT_MAX_LENGTH = 99;
/** Limit for long texts: step instructions and the recipe story. */
export const LONG_TEXT_MAX_LENGTH = 3000;
export const URL_MAX_LENGTH = 500;
export const MAX_GALLERY_PHOTOS = 10;
export const MAX_STEP_PHOTOS = 5;

/** Preparation types whose duration may be left empty (same rule as the recipe_steps table). */
export const OPTIONAL_DURATION_TYPES: readonly string[] = ['NO_HEAT', 'OTHER'];

const wholeNumber: ValidatorFn = ({ value }) =>
  value === null || Number.isInteger(value) ? null : { wholeNumber: true };

const positive: ValidatorFn = ({ value }) => (value === null || value > 0 ? null : { positive: true });

const durationRequired: ValidatorFn = (step) => {
  const { preparationType, durationMinutes } = step.value;
  return preparationType && !OPTIONAL_DURATION_TYPES.includes(preparationType) && durationMinutes === null
    ? { durationRequired: true }
    : null;
};

function text(validators: ValidatorFn[] = []): FormControl<string> {
  return new FormControl('', { nonNullable: true, validators });
}

function files(): FormControl<File[]> {
  return new FormControl<File[]>([], { nonNullable: true });
}

export function createIngredientRow(ingredient: IngredientOption) {
  return new FormGroup({
    ingredientId: new FormControl(ingredient.id, { nonNullable: true }),
    // Optional so ingredients like "salt to taste" need no amount.
    quantity: new FormControl<number | null>(null, positive),
    unitCode: new FormControl(ingredient.defaultUnitCode, {
      nonNullable: true,
      validators: Validators.required,
    }),
    notes: text([Validators.maxLength(SHORT_TEXT_MAX_LENGTH)]),
  });
}

export function createPreparationStep() {
  return new FormGroup(
    {
      title: text([Validators.maxLength(SHORT_TEXT_MAX_LENGTH)]),
      instructions: text([Validators.required, Validators.maxLength(LONG_TEXT_MAX_LENGTH)]),
      preparationType: text([Validators.required]),
      durationMinutes: new FormControl<number | null>(null, [
        wholeNumber,
        Validators.min(1),
        Validators.max(MAX_MINUTES),
      ]),
      photos: files(),
    },
    { validators: durationRequired },
  );
}

export function createRecipeForm() {
  return new FormGroup({
    basics: new FormGroup({
      title: text([Validators.required, Validators.maxLength(SHORT_TEXT_MAX_LENGTH)]),
      mealType: text([Validators.required]),
      dishType: text([Validators.required]),
      dietType: text([Validators.required]),
      servings: new FormControl<number | null>(4, [
        Validators.required,
        wholeNumber,
        Validators.min(1),
        Validators.max(MAX_SERVINGS),
      ]),
      totalMinutes: new FormControl<number | null>(null, [
        Validators.required,
        wholeNumber,
        Validators.min(1),
        Validators.max(MAX_MINUTES),
      ]),
    }),
    ingredients: new FormArray<IngredientRow>([], Validators.required),
    steps: new FormArray([createPreparationStep()], Validators.required),
    media: new FormGroup({
      cover: new FormControl<File | null>(null, Validators.required),
      gallery: files(),
      videoSource: new FormControl<'file' | 'link'>('file', { nonNullable: true }),
      videoFile: new FormControl<File | null>(null),
      videoUrl: text([Validators.maxLength(URL_MAX_LENGTH), Validators.pattern(/^https?:\/\/\S+$/)]),
      country: text([Validators.maxLength(SHORT_TEXT_MAX_LENGTH)]),
      region: text([Validators.maxLength(SHORT_TEXT_MAX_LENGTH)]),
      city: text([Validators.maxLength(SHORT_TEXT_MAX_LENGTH)]),
      story: text([Validators.maxLength(LONG_TEXT_MAX_LENGTH)]),
    }),
  });
}

export type RecipeForm = ReturnType<typeof createRecipeForm>;
export type RecipeFormValue = ReturnType<RecipeForm['getRawValue']>;
export type IngredientRow = ReturnType<typeof createIngredientRow>;
export type PreparationStepGroup = ReturnType<typeof createPreparationStep>;

const MESSAGES: Record<string, (error: Record<string, number>) => string> = {
  required: () => 'This field is required.',
  maxlength: ({ requiredLength }) => `Use at most ${requiredLength} characters.`,
  min: ({ min }) => `Enter at least ${min}.`,
  max: ({ max }) => `Enter at most ${max}.`,
  wholeNumber: () => 'Enter a whole number.',
  positive: () => 'Enter an amount greater than 0.',
  pattern: () => 'Enter a link that starts with http:// or https://.',
};

/** The message for a control's first error, once the user has interacted with it. */
export function fieldError(control: AbstractControl): string | null {
  if (!control.touched || !control.errors) {
    return null;
  }
  const [key, error] = Object.entries(control.errors as ValidationErrors)[0];
  return MESSAGES[key]?.(error) ?? 'This value is not valid.';
}
