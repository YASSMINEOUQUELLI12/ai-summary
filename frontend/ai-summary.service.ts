import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse, HttpHeaders } from '@angular/common/http';
import { Observable, throwError, TimeoutError } from 'rxjs';
import { catchError, timeout } from 'rxjs/operators';

export interface AiSummaryResponse {
  success: boolean;
  summary: string;
}

export interface AiSummaryErrorBody {
  success?: boolean;
  message?: string;
  code?: string;
}

@Injectable({
  providedIn: 'root'
})
export class AiSummaryService {
  private readonly apiUrl = '/api/ai-summary';

  constructor(private http: HttpClient) {}

  summarizePdf(file: File): Observable<AiSummaryResponse> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http
      .post<AiSummaryResponse>(`${this.apiUrl}/summarize`, formData, {
        headers: this.authHeaders()
      })
      .pipe(
        timeout(300000),
        catchError((err: unknown) => {
          if (err instanceof TimeoutError) {
            return throwError(() => new Error(
              'Délai dépassé (5 min). Réduisez le PDF ou vérifiez qu\'Ollama tourne (ollama serve).'));
          }
          if (err instanceof HttpErrorResponse) {
            return throwError(() => new Error(this.resolveErrorMessage(err)));
          }
          return throwError(() => err);
        })
      );
  }

  private authHeaders(): HttpHeaders {
    const token = localStorage.getItem('token');
    return token ? new HttpHeaders({ Authorization: `Bearer ${token}` }) : new HttpHeaders();
  }

  private resolveErrorMessage(err: HttpErrorResponse): string {
    if (err.status === 0) {
      return 'Impossible de joindre le service AI Summary. Démarrez ai-summary-service (port 8089) et Ollama (port 11434).';
    }
    if (err.status === 404) {
      return 'Route AI Summary introuvable (404). Redémarrez ng serve (proxy), puis : docker compose up -d ai-summary-service api-gateway --no-deps';
    }
    if (err.status === 504 || err.status === 408) {
      return 'Délai dépassé pendant l\'analyse IA. Utilisez un PDF plus court (≤10 pages) ou attendez la fin du premier chargement Ollama.';
    }
    const body = err.error as AiSummaryErrorBody | string | null;
    if (body && typeof body === 'object' && body.message) {
      return body.message;
    }
    if (typeof body === 'string' && body.trim()) {
      return body;
    }
    if (err.status === 401) {
      return 'Session expirée. Reconnectez-vous.';
    }
    if (err.status === 422) {
      return 'Le PDF n’a pas pu être résumé. Vérifiez le fichier et qu’Ollama avec le modèle llama3 est disponible.';
    }
    return `Échec de la génération du résumé (${err.status}).`;
  }
}
