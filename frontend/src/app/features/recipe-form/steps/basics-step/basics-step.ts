import { Component, input } from '@angular/core';
import { ReactiveFormsModule } from '@angular/forms';

import {
  MAX_MINUTES,
  MAX_SERVINGS,
  RecipeForm,
  SHORT_TEXT_MAX_LENGTH,
  fieldError,
} from '../../recipe-form';
import { RecipeFormOptions } from '../../recipe-form.models';

@Component({
  selector: 'app-basics-step',
  imports: [ReactiveFormsModule],
  templateUrl: './basics-step.html',
  styleUrl: '../../recipe-form-fields.css',
})
export class BasicsStep {
  readonly group = input.required<RecipeForm['controls']['basics']>();
  readonly options = input.required<RecipeFormOptions>();

  protected readonly error = fieldError;
  protected readonly maxMinutes = MAX_MINUTES;
  protected readonly maxServings = MAX_SERVINGS;
  protected readonly textMaxLength = SHORT_TEXT_MAX_LENGTH;
}
