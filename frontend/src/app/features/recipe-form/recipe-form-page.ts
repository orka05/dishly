import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, effect, inject, input, signal, untracked, viewChild } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { finalize, map } from 'rxjs';

import { SiteNavigation } from '../../layout/site-navigation/site-navigation';
import { ConfirmDialog } from '../../shared/components/confirm-dialog/confirm-dialog';
import { createRecipeForm, fillRecipeForm } from './recipe-form';
import { RecipeFormApi } from './recipe-form-api';
import { CatalogOption } from './recipe-form.models';
import { RecipePreview, RecipePreviewData } from './recipe-preview/recipe-preview';
import { BasicsStep } from './steps/basics-step/basics-step';
import { IngredientsStep } from './steps/ingredients-step/ingredients-step';
import { MediaStep } from './steps/media-step/media-step';
import { PreparationStep } from './steps/preparation-step/preparation-step';

const STEPS = [
  {
    key: 'basics',
    label: 'Basics',
    title: 'Basic information',
    description: 'Name your recipe and choose how it should be categorized.',
  },
  {
    key: 'ingredients',
    label: 'Ingredients',
    title: 'Ingredients',
    description: 'Pick ingredients from the Dishly database and set their amounts.',
  },
  {
    key: 'steps',
    label: 'Preparation',
    title: 'Preparation steps',
    description: 'Describe each step in the order it should be done.',
  },
  {
    key: 'media',
    label: 'Media & story',
    title: 'Photos, video and story',
    description: 'Add a cover photo and tell others where the recipe comes from.',
  },
] as const;

type StepState = 'complete' | 'invalid' | 'pending';

function optionName(options: CatalogOption[], code: string): string | undefined {
  return options.find((option) => option.code === code)?.name;
}

/** `/recipes/new` and `/recipes/:id/edit`: a multi-step form for publishing or editing a recipe. */
@Component({
  selector: 'app-recipe-form-page',
  imports: [
    SiteNavigation,
    RouterLink,
    RecipePreview,
    BasicsStep,
    IngredientsStep,
    PreparationStep,
    MediaStep,
    ConfirmDialog,
  ],
  templateUrl: './recipe-form-page.html',
  styleUrl: './recipe-form-page.css',
})
export class RecipeFormPage {
  /** Route parameter; set when an existing recipe is edited on `/recipes/:id/edit`. */
  readonly id = input<string>();

  private readonly api = inject(RecipeFormApi);
  private readonly router = inject(Router);

  protected readonly options = rxResource({ stream: () => this.api.getOptions() });
  protected readonly recipe = rxResource({
    params: () => this.id(),
    stream: ({ params: id }) => this.api.getRecipe(id),
  });
  /** The form is shown once everything it needs is loaded. */
  protected readonly ready = computed(
    () => this.options.hasValue() && (!this.id() || this.recipe.hasValue()),
  );
  protected readonly loadError = computed(() => {
    const error = (this.options.error() ?? this.recipe.error()) as HttpErrorResponse | undefined;
    if (!error) {
      return null;
    }
    return error.status === 404
      ? 'This recipe does not exist or is not yours.'
      : 'The recipe form could not be loaded.';
  });
  protected readonly form = createRecipeForm();
  protected readonly steps = STEPS;
  protected readonly current = signal(0);
  protected readonly submitting = signal(false);
  protected readonly submitError = signal<string | null>(null);
  private readonly confirmEdit = viewChild.required<ConfirmDialog>('confirmEdit');
  /** Steps the user already left or tried to complete; their errors are shown in the stepper. */
  private readonly checkedSteps = signal<ReadonlySet<number>>(new Set());

  // Reactive forms don't expose signals, so their state is mirrored into one for the stepper and preview.
  private readonly state = toSignal(this.form.events.pipe(map(() => this.snapshot())), {
    initialValue: this.snapshot(),
  });

  protected readonly stepStates = computed(() => {
    const checked = this.checkedSteps();
    return this.state().validSteps.map((valid, index): StepState => {
      if (valid) {
        return 'complete';
      }
      return checked.has(index) ? 'invalid' : 'pending';
    });
  });

  protected readonly allergens = computed(() => {
    if (!this.options.hasValue()) {
      return [];
    }
    const allergensById = new Map(
      this.options.value().ingredients.map(({ id, allergens }) => [id, allergens]),
    );
    const names = this.state().value.ingredients.flatMap(
      ({ ingredientId }) => allergensById.get(ingredientId) ?? [],
    );
    return [...new Set(names)].sort();
  });

  protected readonly preview = computed((): RecipePreviewData => {
    const { basics, ingredients, steps, media } = this.state().value;
    const options = this.options.hasValue() ? this.options.value() : null;
    const tags = options
      ? [
          optionName(options.mealTypes, basics.mealType),
          optionName(options.dishTypes, basics.dishType),
          optionName(options.dietTypes, basics.dietType),
        ].filter((tag) => tag !== undefined)
      : [];
    return {
      title: basics.title.trim() || 'Untitled recipe',
      cover: media.cover,
      tags,
      totalMinutes: basics.totalMinutes,
      servings: basics.servings,
      allergens: this.allergens(),
      ingredientCount: ingredients.length,
      stepCount: steps.length,
      photoCount: (media.cover ? 1 : 0) + media.gallery.length,
      origin: [media.city, media.region, media.country]
        .map((part) => part.trim())
        .filter(Boolean)
        .join(', '),
    };
  });

  constructor() {
    // An edited recipe fills the form once both the recipe and the form options have loaded.
    effect(() => {
      if (this.recipe.hasValue() && this.options.hasValue()) {
        const recipe = this.recipe.value();
        const options = this.options.value();
        untracked(() => fillRecipeForm(this.form, recipe, options));
      }
    });
  }

  protected goTo(index: number): void {
    this.check([this.current()]);
    this.current.set(index);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  protected next(): void {
    if (this.check([this.current()])) {
      this.goTo(this.current() + 1);
    }
  }

  protected submit(): void {
    if (this.submitting()) {
      return;
    }
    if (!this.check(STEPS.map((_, index) => index))) {
      this.goTo(STEPS.findIndex(({ key }) => this.form.controls[key].invalid));
      return;
    }
    if (this.id()) {
      this.confirmEdit().open();
    } else {
      this.save();
    }
  }

  /** Publishes a new recipe or, after the user confirmed it, saves the changes to the edited one. */
  protected save(): void {
    const id = this.id();
    const value = this.form.getRawValue();
    this.submitting.set(true);
    this.submitError.set(null);
    (id ? this.api.update(id, value) : this.api.create(value))
      .pipe(finalize(() => this.submitting.set(false)))
      .subscribe({
        next: () => this.router.navigateByUrl('/profile'),
        error: (error: HttpErrorResponse) =>
          this.submitError.set(
            error.error?.detail ??
              (id ? 'The recipe could not be saved.' : 'The recipe could not be published.') + ' Try again.',
          ),
      });
  }

  /** Shows the errors of the given steps and returns whether they are all valid. */
  private check(indexes: number[]): boolean {
    this.checkedSteps.update((checked) => new Set([...checked, ...indexes]));
    const controls = indexes.map((index) => this.form.controls[STEPS[index].key]);
    controls.forEach((control) => control.markAllAsTouched());
    return controls.every((control) => control.valid);
  }

  private snapshot() {
    return {
      value: this.form.getRawValue(),
      validSteps: STEPS.map(({ key }) => this.form.controls[key].valid),
    };
  }
}
