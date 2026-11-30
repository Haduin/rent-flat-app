### Powiadomienia push (FCM)

Backend wysyła powiadomienia przez Firebase Cloud Messaging, gdy zmienna `FCM_CREDENTIALS_PATH` wskazuje plik
konta serwisowego Firebase (JSON). Bez niej (wartość pusta) backend działa normalnie, a powiadomienia są tylko
logowane. Błędna ścieżka lub błędny plik nie zatrzymują backendu: błąd trafia do logu przy próbie wysłania.

- Plik jest sekretem: trzymaj go w `prod/firebase/` (poza repozytorium), nigdy w `backend/` (Dockerfile kopiuje cały
  ten katalog do obrazu).
- Lokalnie ustaw `FCM_CREDENTIALS_PATH` na pełną ścieżkę pliku z `prod/firebase/` przed `./gradlew run`.
- Produkcyjnie plik jest montowany tylko do odczytu (`:ro`), a `FCM_CREDENTIALS_PATH` ustawiana w
  `prod/flat/docker-compose.yaml` (plik poza repozytorium).

### Budowanie Projektu

1. Zbuduj projekt za pomocą pnpm:
   ```bash
   ./gradle clean jar
   ```
    - Polecenie generuje zoptymalizowane pliki produkcyjne w katalogu `dist/`

### Budowanie Obrazu Docker

2. Zbuduj obraz Docker:
   ```bash
   docker build -t haduin/mieszkania-backend: {tag} .
   ```

### Publikacja Obrazu

3. Zaloguj się do rejestru Docker (np. Docker Hub):
   ```bash
   docker login
   ```

4. Wypchnij obraz do repozytorium:
   ```bash
   docker push haduin/mieszkania-backend:v1.0.0
   ```
