import { environment } from '../../environments/environment';

export function resolveImageUrl(url?: string | null): string | undefined {
  if (!url) {
    return undefined;
  }
  if (/^https?:\/\//i.test(url)) {
    return url;
  }
  const path = url.startsWith('/') ? url : `/${url}`;
  return `${environment.apiUrl}${path}`;
}
