import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AiSummaryService } from '../services/ai-summary.service';
import { finalize } from 'rxjs/operators';

@Component({
  selector: 'app-ai-summary',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './ai-summary.component.html',
  styleUrls: ['./ai-summary.component.css']
})
export class AiSummaryComponent {
  selectedFile: File | null = null;
  selectedFileName = '';
  summary = '';
  generatedAt: Date | null = null;
  isLoading = false;
  loadingHint = '';
  errorMessage = '';
  copySuccess = false;

  /** Au-delà de 8 Mo, le traitement peut être très long sur CPU. */
  private readonly softMaxFileBytes = 8 * 1024 * 1024;

  constructor(private aiSummaryService: AiSummaryService) {}

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    this.errorMessage = '';
    this.copySuccess = false;
    if (!file) {
      this.selectedFile = null;
      this.selectedFileName = '';
      return;
    }
    if (!file.name.toLowerCase().endsWith('.pdf') && file.type !== 'application/pdf') {
      this.errorMessage = 'Veuillez sélectionner un fichier PDF.';
      this.selectedFile = null;
      this.selectedFileName = '';
      input.value = '';
      return;
    }
    this.selectedFile = file;
    this.selectedFileName = file.name;
    if (file.size > this.softMaxFileBytes) {
      this.errorMessage =
        'PDF volumineux : le résumé peut prendre plusieurs minutes. Pour aller plus vite, utilisez un PDF plus court (≤ 20 pages).';
    }
  }

  get selectedFileSizeLabel(): string {
    if (!this.selectedFile) {
      return '';
    }
    const mb = this.selectedFile.size / (1024 * 1024);
    return mb >= 1 ? `${mb.toFixed(1)} Mo` : `${Math.round(this.selectedFile.size / 1024)} Ko`;
  }

  generateSummary(): void {
    if (!this.selectedFile) {
      this.errorMessage = 'Sélectionnez un fichier PDF avant de générer le résumé.';
      return;
    }
    this.isLoading = true;
    this.loadingHint = 'Extraction de la structure (titres / intertitres), puis résumé IA…';
    this.errorMessage = '';
    this.copySuccess = false;
    this.summary = '';
    this.generatedAt = null;

    this.aiSummaryService
      .summarizePdf(this.selectedFile)
      .pipe(finalize(() => {
        this.isLoading = false;
        this.loadingHint = '';
      }))
      .subscribe({
        next: (response) => {
          if (!response?.success || !response.summary?.trim()) {
            this.errorMessage = 'Aucun résumé n’a été retourné par le service.';
            return;
          }
          this.summary = response.summary.trim();
          this.generatedAt = new Date();
        },
        error: (err: Error) => {
          this.errorMessage = err.message || 'Erreur lors de la génération du résumé.';
        }
      });
  }

  get characterCount(): number {
    return this.summary?.length ?? 0;
  }

  async copySummary(): Promise<void> {
    if (!this.summary) {
      return;
    }
    try {
      await navigator.clipboard.writeText(this.summary);
      this.copySuccess = true;
      setTimeout(() => (this.copySuccess = false), 2500);
    } catch {
      this.errorMessage = 'Copie impossible dans le presse-papiers.';
    }
  }

  downloadSummary(): void {
    if (!this.summary) {
      return;
    }
    const baseName = this.selectedFileName.replace(/\.pdf$/i, '') || 'document';
    const blob = new Blob([this.summary], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = `${baseName}-summary.txt`;
    anchor.click();
    URL.revokeObjectURL(url);
  }
}
