import { HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { ResolveFn } from '@angular/router';
import { catchError, of } from 'rxjs';

import { RecipeDetails } from '../../core/models/recipe.models';
import { RecipeApi } from '../../core/recipe-api';

export type RecipePageData = RecipeDetails | 'not-found' | 'error';

export const resolveRecipe: ResolveFn<RecipePageData> = (route) => {
  const id = route.paramMap.get('id');
  if (!id || !/^[1-9]\d*$/.test(id)) return 'not-found';

  return inject(RecipeApi)
    .getDetails(id)
    .pipe(
      catchError((error: HttpErrorResponse) =>
        of<'not-found' | 'error'>(error.status === 404 ? 'not-found' : 'error'),
      ),
    );
};
