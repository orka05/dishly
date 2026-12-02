export function recipeImageUrl(path: string): string {
  return /^(?:https?:)?\/\//i.test(path) ? path : '/api/' + path.replace(/^\/+/, '');
}
