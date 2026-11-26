# Aplikacja Android (demo, debug)

## Opis

Natywny klient Android (Kotlin, Jetpack Compose) tego samego backendu co frontend webowy. Odwzorowuje widoki i działania nowego UI webowego (`/protected/v2`):

- logowanie formularzem w aplikacji (login i hasło użytkownika realmu `mieszkanie_realm`),
- dolny pasek z zakładkami Dashboard, Wpłaty, Koszty, Kontrakty i Więcej (Mieszkania, Osoby, Szablony kosztów, wylogowanie z potwierdzeniem),
- Dashboard ze statystykami, mieszkania ze szczegółami i pokojami, osoby, kontrakty z historią zmian, wpłaty, koszty i szablony kosztów, razem z formularzami dodawania, edycji i potwierdzania jak w webie,
- wspólny wybór miesiąca dla Wpłat i Kosztów oraz odświeżanie list przez przeciągnięcie.

Aplikacja istnieje wyłącznie w wariancie debug (`pl.chodan.mieszkania.debug`) i jest instalowana przez ADB na emulatorze. Łączy się z lokalnym stackiem (`db/docker-compose.yaml` i backend) przez tunel `adb reverse`. Wariant release jest wyłączony w buildzie.

To osobny build Gradle (`android/`, jeden moduł `:app`), niezależny od `backend/` i `frontend/`.

## Technologie

| Obszar               | Technologia                                                                  | Wersja                     |
| -------------------- | ---------------------------------------------------------------------------- | -------------------------- |
| Build                | Android Gradle Plugin / Gradle (wrapper)                                     | 9.5.1 / 9.9.1              |
| Język                | Kotlin (KSP)                                                                 | 2.4.21 (KSP 2.3.14)        |
| UI                   | Jetpack Compose (BOM), Material 3                                            | BOM 2026.09.00             |
| Nawigacja            | Navigation 3 (`navigation3-runtime`/`-ui`)                                   | 1.2.1                      |
| DI                   | Hilt (`hilt-lifecycle-viewmodel-compose`)                                    | 2.60.1 (1.4.0)             |
| HTTP                 | Ktor Client (OkHttp, Auth bearer, kotlinx-serialization)                     | 3.6.1                      |
| Klient API           | openapi-generator, generator `kotlin`, biblioteka `multiplatform`            | 7.27.0                     |
| Logowanie            | własny klient Keycloaka na Ktorze (password grant, refresh token, logout)   | —                          |
| Przechowywanie sesji | DataStore Preferences, szyfrowane kluczem AES-GCM z Android Keystore         | DataStore 1.3.0            |
| Testy                | JUnit 4, kotlinx-coroutines-test, `ktor-client-mock` (tylko testy JVM)       | 4.13.2 / 1.11.0 / 3.6.1    |
| SDK                  | `compileSdk` / `targetSdk` / `minSdk`                                        | 37 / 36 / 26               |

Wersje są zdefiniowane w `gradle/libs.versions.toml`. Aplikacja nie używa AppAuth ani Custom Tabs.

## Wymagania

- Android Studio (z wbudowanym JBR) albo samodzielny JDK 21 (build używa `jvmToolchain(21)`).
- Android SDK: platforma API 37 (`platforms;android-37.0`), Build Tools 36, Platform-Tools (`adb`).
- Emulator: dowolny AVD z API 26 lub nowszym. Sprawdzone na obrazie API 36 (Pixel 7 Pro); API 37 nie zostało jeszcze sprawdzone.
- Plik `android/local.properties` ze ścieżką do SDK (jest w `.gitignore`, każdy tworzy go u siebie):

  ```properties
  # domyślna lokalizacja SDK z Android Studio (%LOCALAPPDATA%\Android\Sdk); <użytkownik> to nazwa konta Windows
  sdk.dir=C\:\\Users\\<użytkownik>\\AppData\\Local\\Android\\Sdk
  ```

  Lokalizacja SDK może być inna, jeśli zmieniono ją przy instalacji (np. `sdk.dir=D\:\\<katalog SDK>`); sprawdź ją w *Settings → Languages & Frameworks → Android SDK*. Zmienna `ANDROID_HOME` nie jest wymagana do buildu, ale `adb-reverse.ps1` używa jej do znalezienia `adb`, jeśli SDK nie leży w domyślnym miejscu.
- Uruchomiony lokalny stack z `db/` (zobacz `db/README.md`) i backend na porcie 8080.

Globalny Gradle nie jest potrzebny, wystarczy wrapper `./gradlew` w katalogu `android/`.

## Konfiguracja Keycloaka

Aplikacja loguje się jako klient `mieszkanie_android`: publiczny (bez sekretu), z włączonym `directAccessGrantsEnabled=true` (password grant).

### Świeży wolumen

Na nowym wolumenie `keycloak_postgres_data` skrypt `db/keycloak/init.keycloak.sh` tworzy realm, klienta webowego, użytkownika testowego i klienta `mieszkanie_android`. Uruchom go po starcie kontenerów (z katalogu głównego repo):

```bash
# Git Bash: bez MSYS_NO_PATHCONV ścieżki /opt/keycloak/... zostaną przepisane na ścieżki Windows
MSYS_NO_PATHCONV=1 ./db/keycloak/init.keycloak.sh
```

### Istniejący wolumen

Skrypt można uruchomić ponownie na istniejącym wolumenie. Blok klienta Android tworzy klienta, jeśli go nie ma, a potem zawsze go aktualizuje: włącza direct access grants, wyłącza nieużywany *Standard flow* i czyści redirect URI oraz atrybuty PKCE. Ponowne uruchomienie naprawia więc też klienta utworzonego starszą wersją skryptu.

- Starsze bloki skryptu używają `docker exec -it`, więc potrzebują terminala z TTY (np. Git Bash w Windows Terminal, nie wyjście przechwytywane przez IDE).
- Dla realmu, klienta webowego i użytkownika, które już istnieją, Keycloak zwraca błędy 409 (Conflict). Są niegroźne.

### Ręcznie w konsoli administracyjnej

Jeśli skrypt nie działa, klienta można utworzyć w http://localhost:8081 (`admin` / `admin`):

1. Realm `mieszkanie_realm` → *Clients* → *Create client*.
2. *Client ID*: `mieszkanie_android`, typ OpenID Connect.
3. *Client authentication*: Off (klient publiczny).
4. *Authentication flow*: zaznacz *Direct access grants*. *Standard flow* możesz odznaczyć, aplikacja go nie używa.
5. Zapisz. Redirect URI nie są potrzebne do logowania hasłem.

## Odświeżenie spec-a

Klient API jest generowany podczas buildu z zapisanej w repo kopii `android/openapi/openapi.json`, więc build nie wymaga działającego backendu. Po zmianie API w backendzie odśwież kopię (backend musi działać na porcie 8080):

```bash
curl -fsS http://localhost:8080/openapi.json -o android/openapi/openapi.json
```

```powershell
Invoke-WebRequest http://localhost:8080/openapi.json -OutFile android/openapi/openapi.json
```

Następny build wygeneruje klienta od nowa (`app/build/generated/openapi`, generator `kotlin`, biblioteka `multiplatform`, kotlinx-serialization). Nie ustawiaj opcji `serializationLibrary`: biblioteka `multiplatform` sama wymusza kotlinx, a jawne ustawienie dubluje adnotację `@Serializable`. Wygenerowanego kodu nie edytuje się ręcznie; zmiany wprowadza się w backendzie albo w opcjach generatora w `app/build.gradle.kts`.

## Uruchomienie

Kolejność ma znaczenie:

1. Stack Docker (z katalogu głównego repo):

   ```bash
   docker compose -f db/docker-compose.yaml up -d
   ```

2. Backend na porcie 8080 (zobacz `backend/README.md`).
3. Emulator (z Device Managera w Android Studio albo `emulator -avd <nazwa>`). Sprawdź, czy jest widoczny w `adb devices`.
4. Tunel portów emulatora na hosta:

   ```powershell
   pwsh android/adb-reverse.ps1
   ```

   Skrypt ustawia `adb reverse` dla portów 8080 (backend) i 8081 (Keycloak) i wypisuje aktywne reguły. Aplikacja łączy się z `http://localhost:8080` i `http://localhost:8081`, a nie z `10.0.2.2`, bo backend akceptuje tylko tokeny z issuerem `http://localhost:8081/realms/mieszkanie_realm`. Tunel jest potrzebny, żeby issuer w tokenie był taki sam jak dla frontendu webowego.

5. Instalacja aplikacji:

   ```bash
   cd android
   ./gradlew :app:installDebug
   ```

6. Uruchom „Mieszkania” na emulatorze i zaloguj się jako `myuser` / `mypassword` (zobacz `db/README.md`).

Testy jednostkowe (JVM, nie wymagają emulatora ani backendu):

```bash
cd android
./gradlew :app:testDebugUnitTest
```

## Diagnostyka

| Objaw | Przyczyna | Rozwiązanie |
| ----- | --------- | ----------- |
| Baner „Brak połączenia z serwerem.” na ekranie logowania albo błąd sieci na liście mieszkań | Backend albo Keycloak nie działa, albo tunel `adb reverse` zniknął. Reguły `adb reverse` są kasowane przy każdym ponownym połączeniu adb z emulatorem (zdarza się to często w emulatorze osadzonym w Android Studio) i po restarcie adb. | Sprawdź `adb reverse --list`. Uruchom ponownie `pwsh android/adb-reverse.ps1`. Żeby tunel był stabilniejszy, uruchamiaj emulator w osobnym oknie zamiast w panelu Android Studio. Po przywróceniu tunelu użyj „Spróbuj ponownie”; sesja nie jest tracona. Ten sam błąd pojawia się, gdy Keycloak przy odświeżaniu tokenu odpowie 5xx lub 429. |
| Baner „Nieprawidłowy login lub hasło.” | Keycloak odrzucił dane logowania (`invalid_grant`): zły login lub hasło, albo użytkownik nie istnieje w `mieszkanie_realm`. | Zaloguj się jako `myuser` / `mypassword`. Jeśli użytkownika nie ma, uruchom `init.keycloak.sh` (sekcja „Konfiguracja Keycloaka”). |
| Baner „Logowanie nie powiodło się.” przy poprawnych danych | Klient `mieszkanie_android` nie istnieje albo nie ma włączonych direct access grants (Keycloak odpowiada `unauthorized_client` lub `invalid_client`; szczegóły w logcat, tag `KeycloakAuthRepository`). | Uruchom ponownie `init.keycloak.sh` (sekcja „Istniejący wolumen”): utworzy klienta albo włączy mu `directAccessGrantsEnabled=true`. |
| Po dłuższej przerwie aplikacja pokazuje na chwilę szkielet listy, a potem ekran logowania z banerem „Sesja wygasła…” (backend zwraca 401) | Refresh token wygasł: limity sesji Keycloaka (SSO Session Idle 30 min, SSO Session Max 10 h). | Zaloguj się ponownie. To zachowanie oczekiwane (zobacz „Ograniczenia demo”). |
| W trakcie pracy ekran logowania z banerem „Sesja wygasła…”, a ponowne logowanie kończy się banerem „Logowanie nie powiodło się.” | Keycloak odrzucił odświeżenie tokenu błędem 4xx innym niż `invalid_grant` (np. `invalid_client` / `unauthorized_client`: klient wyłączony, usunięty albo bez direct access grants). Każde takie odrzucenie kończy sesję; status i kod błędu są w logcat (tag `KeycloakAuthRepository`). | Uruchom ponownie `init.keycloak.sh` (sekcja „Istniejący wolumen”), potem zaloguj się ponownie. |
| `docker compose up` kończy się błędem `EACCES` / „access permissions” przy bindowaniu portu (np. 61500) | Windows (WinNAT) zarezerwował zakres portów. | W terminalu administratora: `net stop winnat && net start winnat`, potem ponownie `docker compose up -d`. |
| Polecenia `kcadm.sh` w Git Bash zgłaszają brak pliku, a ścieżka zaczyna się od `C:/Program Files/Git/opt/...` | Git Bash (MSYS) przepisuje argumenty zaczynające się od `/` na ścieżki Windows. | Poprzedź polecenie `MSYS_NO_PATHCONV=1`. |
| Build zgłasza „SDK location not found” | Brak `android/local.properties` albo zła ścieżka `sdk.dir`. | Utwórz plik zgodnie z sekcją „Wymagania” i wskaż katalog SDK z Android Studio. |
| `adb-reverse.ps1`: „Nie znaleziono adb.exe” | SDK nie leży w `%LOCALAPPDATA%\Android\Sdk`, a `ANDROID_HOME` nie jest ustawione. | Ustaw `ANDROID_HOME` na katalog SDK (np. `$env:ANDROID_HOME = 'D:\<katalog SDK>'`). |
| `adb-reverse.ps1`: „adb reverse tcp:… nie powiodło się” | Emulator nie działa albo nie jest jeszcze widoczny dla adb. | Uruchom emulator, poczekaj na `adb devices`, uruchom skrypt ponownie. |

## Ograniczenia demo

- **Logowanie hasłem w aplikacji to kompromis tylko dla demo debug.** Aplikacja widzi hasło użytkownika i wysyła je do Keycloaka (Resource Owner Password Credentials grant). RFC 8252 odradza ten przepływ w aplikacjach natywnych, a OAuth 2.1 go usuwa. Nie działa przy nim SSO z przeglądarką, 2FA ani zewnętrzni dostawcy tożsamości. Wersja produkcyjna powinna wrócić do logowania w przeglądarce (Custom Tab, Authorization Code + PKCE); zobacz poprawkę do ADR-002 w `.maister/tasks/development/2026-11-17-android-compose-demo-app/analysis/research-context/decision-log.md`.
- **Limity sesji Keycloaka.** Realm używa ustawień domyślnych: SSO Session Idle 30 min, SSO Session Max 10 h, bez `offline_access`. Wygaśnięcie access tokenu (5 min) jest niewidoczne, bo aplikacja odświeża go zawczasu. Gdy jednak wygaśnie refresh token, aplikacja po uruchomieniu na chwilę pokazuje szkielet listy, a potem prosi o ponowne logowanie z banerem „Sesja wygasła…”. Zmiana czasów sesji realmu nie wchodzi w zakres demo.
- Tylko wariant debug, instalowany przez ADB. Nie ma wariantu release, podpisywania, R8 ani dystrybucji.
- Ruch bez TLS (cleartext) jest dozwolony tylko w wariancie debug i tylko dla `localhost` / `127.0.0.1` (`src/debug/res/xml/network_security_config.xml`).
- Działa tylko przez tunel `adb reverse` (emulator albo telefon po USB). Telefon połączony samym Wi-Fi nie jest obsługiwany.
- Backend nie filtruje danych po użytkowniku, więc każdy użytkownik realmu widzi wszystkie mieszkania. Wystarcza to dla demo jednoosobowego, ale blokuje szerszą dystrybucję.
- Zakres funkcji odpowiada widokom web v2 (`/protected/v2`). Poza zakresem są: usuwanie osób, lista wszystkich wpłat (bez podziału na miesiące), praca offline i powiadomienia.
- Tylko jasny motyw. Aplikacja ignoruje systemowy tryb ciemny.
- Na tabletach aplikacja używa układu telefonu: treść jest wyśrodkowana i ma najwyżej 840 dp szerokości.
- Sprawdzone na emulatorze API 36; API 37 nie zostało jeszcze sprawdzone.

## Licencje czcionek

Aplikacja zawiera czcionki Sora i Public Sans (`app/src/main/res/font`). Obie są na licencji SIL Open Font License 1.1. Teksty licencji są w `licenses/OFL-Sora.txt` i `licenses/OFL-PublicSans.txt`.
