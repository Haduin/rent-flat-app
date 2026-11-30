# Lokalne środowisko dev (docker-compose)

`docker-compose.yaml` w tym katalogu uruchamia trzy kontenery: bazę danych aplikacji, bazę danych Keycloaka i sam Keycloak.

## Dostęp

| Usługa                                            | Adres                                             | Login    | Hasło        |
| ------------------------------------------------- | ------------------------------------------------- | -------- | ------------ |
| Backend (Ktor)                                    | http://localhost:8080                             | —        | —            |
| Frontend (Vite)                                   | http://localhost:5173                             | —        | —            |
| Postgres (aplikacja)                              | localhost:61500, baza `mydb`                      | `myuser` | `mypassword` |
| Postgres (Keycloak)                               | wewnętrzny, sieć `keycloak_network`, baza `mydb`  | `myuser` | `mypassword` |
| Keycloak admin console                            | http://localhost:8081                             | `admin`  | `admin`      |
| Aplikacja — realm `mieszkanie_realm` (login w UI) | http://localhost:5173 (przekierowuje na Keycloak) | `myuser` | `mypassword` |
| Aplikacja Android (debug, emulator)               | klient `mieszkanie_android`, przez `adb reverse`  | `myuser` | `mypassword` |

Realm `mieszkanie_realm`, klienci `mieszkanie_client_id` (web) i `mieszkanie_android` (Android) oraz użytkownik testowy są utrwalone w wolumenie `keycloak_postgres_data`. W repo nie ma pliku importu realmu: na świeżym wolumenie tworzy je skrypt `keycloak/init.keycloak.sh`, uruchamiany po starcie kontenerów (sekcja „Konfiguracja Keycloaka”).

## Uruchomienie

```bash
cd db
docker compose up -d
```

## Konfiguracja Keycloaka

Na świeżym wolumenie (z katalogu głównego repo, kontenery muszą działać):

```bash
# Git Bash: bez MSYS_NO_PATHCONV ścieżki /opt/keycloak/... zostaną przepisane na ścieżki Windows
MSYS_NO_PATHCONV=1 ./db/keycloak/init.keycloak.sh
```

### Ponowne uruchomienie na istniejącym wolumenie

Skrypt można uruchomić ponownie, np. żeby dodać klienta `mieszkanie_android` do wolumenu sprzed jego wprowadzenia:

- Uruchamiaj go w terminalu z TTY (np. Git Bash w Windows Terminal). Starsze bloki używają `docker exec -it` i bez TTY się nie wykonają.
- Realm, klient webowy i użytkownik już istnieją, więc Keycloak zwraca dla nich błędy 409 (Conflict). Są niegroźne.
- Blok klienta Android tworzy klienta, jeśli go nie ma, a potem zawsze go aktualizuje (direct access grants włączone, *Standard flow* wyłączony). Ponowne uruchomienie naprawia więc też klienta utworzonego starszą wersją skryptu.

Ręczną konfigurację klienta w konsoli administracyjnej opisuje `android/README.md` (sekcja „Konfiguracja Keycloaka”).

## Aplikacja Android

Uruchomienie aplikacji Android na emulatorze (tunel `adb reverse`, instalacja, diagnostyka) opisuje `android/README.md`.
