# Aplikacja Android

## Opis

Natywny klient Android (Kotlin, Jetpack Compose) tego samego backendu co frontend webowy. Odwzorowuje widoki i działania nowego UI webowego (`/protected/v2`):

- logowanie formularzem w aplikacji (login i hasło użytkownika realmu `mieszkanie_realm`),
- dolny pasek z zakładkami Dashboard, Wpłaty, Koszty, Kontrakty i Więcej (Mieszkania, Osoby, Szablony kosztów, wylogowanie z potwierdzeniem),
- Dashboard ze statystykami, mieszkania ze szczegółami i pokojami, osoby, kontrakty z historią zmian, wpłaty, koszty i szablony kosztów, razem z formularzami dodawania, edycji i potwierdzania jak w webie,
- wspólny wybór miesiąca dla Wpłat i Kosztów oraz odświeżanie list przez przeciągnięcie,
- powiadomienia push o potwierdzonych wpłatach (opcjonalne, zobacz „Powiadomienia push”).

Wariant debug (`pl.chodan.mieszkania.debug`, „Mieszkania (debug)”) łączy się z lokalnym stackiem (`db/docker-compose.yaml` i backend) przez tunel `adb reverse`. Wariant release (`pl.chodan.mieszkania`, „Mieszkania”) łączy się z serwerami produkcyjnymi i jest instalowany ręcznie z pliku APK (zobacz „Wydanie release”). Oba mogą być zainstalowane obok siebie.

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
| Push                 | Firebase Cloud Messaging (BOM), plugin google-services, `kotlinx-coroutines-play-services` (`await()` na zadaniach Firebase) | BOM 35.2.0 / 4.4.4 / 1.11.0 |
| SDK                  | `compileSdk` / `targetSdk` / `minSdk`                                        | 37 / 36 / 26               |

Wersje są zdefiniowane w `gradle/libs.versions.toml`. Aplikacja nie używa AppAuth ani Custom Tabs.

## Wymagania

- Android Studio (z wbudowanym JBR) albo samodzielny JDK 21 (build używa `jvmToolchain(21)`).
- Android SDK: platforma API 37 (`platforms;android-37.0`), Build Tools 36, Platform-Tools (`adb`).
- Emulator: dowolny AVD z API 26 lub nowszym. Sprawdzone na obrazie API 36 (Pixel 7 Pro); API 37 nie zostało jeszcze sprawdzone. Powiadomienia push wymagają obrazu „Google APIs” albo „Google Play” (czysty obraz AOSP nie ma usług Google) i dostępu emulatora do internetu.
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

### Scope `offline_access`

Aplikacja prosi przy logowaniu o scope `offline_access`. Lokalnie nie wymaga to żadnych zmian: Keycloak domyślnie daje nowemu klientowi opcjonalny scope `offline_access`, a użytkownikom realmu rolę `offline_access` (przez `default-roles-<realm>`).

**Produkcyjny Keycloak musi na to pozwalać.** Klient `mieszkanie_android` musi mieć `offline_access` wśród *Client scopes* (Optional), a użytkownicy rolę realmu `offline_access`. W przeciwnym razie logowanie w aplikacji kończy się banerem „Logowanie nie powiodło się.”.

### Czas życia sesji offline (zalecenie dla produkcji)

**Przychodzące powiadomienia same odnawiają sesję offline.** Przed pokazaniem powiadomienia aplikacja sprawdza sesję i odświeża nieaktualny token, więc okno Offline Session Idle (domyślnie 30 dni) przesuwa się bez udziału użytkownika. Przy wyłączonym Offline Session Max (domyślnie) sesja na zgubionym albo oddanym telefonie może trwać bezterminowo, dopóki powiadomienia przychodzą częściej niż co 30 dni. Telefon nadal pokazuje wtedy najemców i kwoty, a przez aplikację widać wszystkie dane.

Na produkcyjnym realmie zalecane jest włączenie limitu: *Realm settings* → *Sessions* → *Offline session settings* → *Offline Session Max Limited*, a *Offline Session Max* ustawione np. na 30–90 dni. Po upływie limitu trzeba zalogować się w aplikacji ponownie. Skrypt `init.keycloak.sh` i lokalny realm tego nie zmieniają.

### Zgubione urządzenie

Unieważnienie sesji offline w konsoli administracyjnej:

1. Realm `mieszkanie_realm` → *Users* → wybierz użytkownika → zakładka *Consents*.
2. W wierszu klienta `mieszkanie_android` (z dopiskiem „Offline Token”) wybierz *Revoke*. Unieważnia to sesje offline tego użytkownika w tym kliencie na wszystkich jego urządzeniach.
3. Jeśli hasło mogło być znane znalazcy, zmień je (*Credentials* → *Reset password*). Nie zakładaj, że sama zmiana hasła albo wylogowanie w zakładce *Sessions* zastępuje krok 2.
4. Odśwież zakładkę *Consents* i sprawdź, że wpisu „Offline Token” już nie ma.
5. Usuń urządzenia użytkownika z listy odbiorców powiadomień. Unieważnienie sesji tego nie robi, więc bez tego kroku backend nadal wysyła na telefon najemców i kwoty. W bazie aplikacji wykonaj (identyfikator to pole *ID* na stronie użytkownika w konsoli):

   ```sql
   DELETE FROM flat.push_device WHERE user_subject = '<ID użytkownika>';
   ```

   Usuwa to wszystkie jego urządzenia; pozostałe zarejestrują się ponownie przy następnym uruchomieniu aplikacji z ważną sesją. Ten sam krok wykonaj, gdy wyłączasz lub usuwasz użytkownika.

Wydany wcześniej access token działa jeszcze do wygaśnięcia (5 min). Telefon bez sieci może do czasu ponownego połączenia uznawać sesję za ważną.

Tej procedury nie sprawdzono na żywej sesji. Opiera się na kodzie Admin REST API Keycloaka 26.8.2 (cofnięcie zgody klienta usuwa też jego tokeny offline), więc przy pierwszym użyciu nie pomijaj kroku 4.

## Konfiguracja Firebase (powiadomienia push)

Firebase jest opcjonalny. Bez pliku `android/app/google-services.json` aplikacja buduje się i działa normalnie, ale z wyłączonymi powiadomieniami push (`BuildConfig.PUSH_ENABLED = false`).

Żeby je włączyć:

1. W [konsoli Firebase](https://console.firebase.google.com) otwórz projekt, do którego należy konto serwisowe używane przez backend.
2. Dodaj aplikację Android z nazwą pakietu `pl.chodan.mieszkania.debug` (z sufiksem `.debug`).
3. Pobierz `google-services.json` i zapisz go jako `android/app/google-services.json`. Plik jest w `.gitignore`, nie commituj go.
4. Przebuduj aplikację. Build sam zastosuje plugin google-services i ustawi `PUSH_ENABLED = true`.

Backend wysyła prawdziwe powiadomienia tylko wtedy, gdy ma ustawione `FCM_CREDENTIALS_PATH` (zobacz `backend/README.md`).

## Powiadomienia push

- Gdy wpłata staje się opłacona (potwierdzenie albo ostatnia wpłata częściowa), każdy inny zalogowany użytkownik dostaje powiadomienie „Wpłata potwierdzona” z najemcą, kwotą, mieszkaniem i miesiącem. Osoba, która potwierdziła wpłatę, go nie dostaje. Wpłata częściowa, która nie domyka kwoty, nie wysyła nic.
- Dotknięcie powiadomienia otwiera Wpłaty w miesiącu tej wpłaty. Po dotknięciu w stanie wylogowanym albo z wygasłą sesją aplikacja przechodzi tam po zalogowaniu (o ile jej proces nie został w międzyczasie zakończony).
- Urządzenie rejestruje się po zalogowaniu i przy zmianie tokenu FCM, a wyrejestrowuje przy wylogowaniu. Nieudana rejestracja (np. bez sieci) jest ponawiana po powrocie aplikacji na pierwszy plan.
- Przed pokazaniem powiadomienia aplikacja sprawdza sesję i pomija je, gdy sesji nie ma albo wygasła. Jeśli nie da się tego sprawdzić (np. offline), zalogowana sesja wystarcza.
- Sesja jest sesją offline Keycloaka (scope `offline_access`), więc powiadomienia przychodzą także wtedy, gdy aplikacja od dawna nie była otwierana (zobacz „Ograniczenia demo”).
- Na Androidzie 13 i nowszym aplikacja zbudowana z powiadomieniami raz na instalację prosi o zgodę na nie. Po odmowie nie pyta ponownie; zgodę można nadać w ustawieniach systemu.
- Aplikacja nie ma własnego przełącznika. Powiadomienia wyłącza się w ustawieniach systemu, w kanale „Wpłaty”.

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

## Wydanie release

### Jednorazowo

1. **Klucz podpisujący** (`keytool` jest częścią JDK; można też użyć tego z `jbr\bin` Android Studio):

   ```powershell
   New-Item -ItemType Directory -Force C:\klucze
   & "C:\Program Files\Java\jdk-21\bin\keytool.exe" -genkeypair -v -keystore C:\klucze\mieszkania.jks -alias mieszkania -keyalg RSA -keysize 4096 -validity 10000
   ```

   Zrób kopię pliku i hasła poza komputerem. Bez nich nie da się zaktualizować zainstalowanej aplikacji, trzeba ją odinstalować.
2. **`android/release.properties`** (jest w `.gitignore`; wzór w `release.properties.example`). `KEYSTORE_FILE=C:/klucze/mieszkania.jks`, a `KEY_PASSWORD` to to samo co `KEYSTORE_PASSWORD` (keytool nie pyta o osobne).
3. **Firebase:** w tym samym projekcie dodaj aplikacje `pl.chodan.mieszkania` i `pl.chodan.mieszkania.debug`, potem pobierz `google-services.json` i zapisz w `android/app/`. Plik musi zawierać obie, inaczej build brakującego wariantu kończy się błędem „No matching client found for package name”. Bez pliku release buduje się z wyłączonymi powiadomieniami.
4. **Keycloak produkcyjny:** klient `mieszkanie_android` (*Client authentication* Off, *Direct access grants*), scope `basic` (Default) i `offline_access` (Optional), użytkownicy z rolą `offline_access`, włączone *Offline Session Max* i *Brute force detection*. Sprawdź w *Client scopes → Evaluate*, że access token tego klienta i klienta webowego zawiera `sub`.
5. **Backend produkcyjny:** kopia bazy, nowy obraz z własnym tagiem, plik konta serwisowego Firebase na serwerze i `FCM_CREDENTIALS_PATH` w compose (zobacz `backend/README.md`). Frontend i backend powinny pochodzić z tego samego stanu kodu co aplikacja.

### Przy każdym wydaniu

1. Podnieś `versionCode` (i `versionName`) w `app/build.gradle.kts`.
2. Zbuduj:

   ```powershell
   cd android
   .\gradlew :app:assembleRelease
   ```

3. Zainstaluj `android/app/build/outputs/apk/release/app-release.apk`: `adb install -r <ścieżka>` albo skopiuj na telefon, otwórz i zezwól na instalację z tego źródła.

Brak wartości w `release.properties`, adres bez `https://` albo brak pliku klucza zatrzymują build z listą problemów. Wariant debug nie potrzebuje tego pliku.

## Diagnostyka

| Objaw | Przyczyna | Rozwiązanie |
| ----- | --------- | ----------- |
| Baner „Brak połączenia z serwerem.” na ekranie logowania albo błąd sieci na liście mieszkań | Backend albo Keycloak nie działa, albo tunel `adb reverse` zniknął. Reguły `adb reverse` są kasowane przy każdym ponownym połączeniu adb z emulatorem (zdarza się to często w emulatorze osadzonym w Android Studio) i po restarcie adb. | Sprawdź `adb reverse --list`. Uruchom ponownie `pwsh android/adb-reverse.ps1`. Żeby tunel był stabilniejszy, uruchamiaj emulator w osobnym oknie zamiast w panelu Android Studio. Po przywróceniu tunelu użyj „Spróbuj ponownie”; sesja nie jest tracona. Ten sam błąd pojawia się, gdy Keycloak przy odświeżaniu tokenu odpowie 5xx lub 429. |
| Baner „Nieprawidłowy login lub hasło.” | Keycloak odrzucił dane logowania (`invalid_grant`): zły login lub hasło, albo użytkownik nie istnieje w `mieszkanie_realm`. | Zaloguj się jako `myuser` / `mypassword`. Jeśli użytkownika nie ma, uruchom `init.keycloak.sh` (sekcja „Konfiguracja Keycloaka”). |
| Baner „Logowanie nie powiodło się.” przy poprawnych danych | Klient `mieszkanie_android` nie istnieje albo nie ma włączonych direct access grants (Keycloak odpowiada `unauthorized_client` lub `invalid_client`; szczegóły w logcat, tag `KeycloakAuthRepository`). | Uruchom ponownie `init.keycloak.sh` (sekcja „Istniejący wolumen”): utworzy klienta albo włączy mu `directAccessGrantsEnabled=true`. |
| Po dłuższej przerwie aplikacja pokazuje na chwilę szkielet listy, a potem ekran logowania z banerem „Sesja wygasła…” (backend zwraca 401) | Refresh token wygasł albo sesja offline została unieważniona: ponad 30 dni bez odświeżenia tokenu (Offline Session Idle), usunięcie sesji w konsoli administracyjnej. Sesja z logowania bez `offline_access` (starsza wersja aplikacji) wygasa po 30 min bezczynności albo po 10 h. | Zaloguj się ponownie. To zachowanie oczekiwane (zobacz „Ograniczenia demo”). |
| Baner „Logowanie nie powiodło się.” przy poprawnych danych, a w logcat `error=not_allowed` albo `error=invalid_scope` | Keycloak nie pozwala na `offline_access`: użytkownik nie ma roli `offline_access` albo klient nie ma tego scope. | Zobacz „Scope `offline_access`” w sekcji „Konfiguracja Keycloaka”. |
| W trakcie pracy ekran logowania z banerem „Sesja wygasła…”, a ponowne logowanie kończy się banerem „Logowanie nie powiodło się.” | Keycloak odrzucił odświeżenie tokenu błędem 4xx innym niż `invalid_grant` (np. `invalid_client` / `unauthorized_client`: klient wyłączony, usunięty albo bez direct access grants). Każde takie odrzucenie kończy sesję; status i kod błędu są w logcat (tag `KeycloakAuthRepository`). | Uruchom ponownie `init.keycloak.sh` (sekcja „Istniejący wolumen”), potem zaloguj się ponownie. |
| `docker compose up` kończy się błędem `EACCES` / „access permissions” przy bindowaniu portu (np. 61500) | Windows (WinNAT) zarezerwował zakres portów. | W terminalu administratora: `net stop winnat && net start winnat`, potem ponownie `docker compose up -d`. |
| Polecenia `kcadm.sh` w Git Bash zgłaszają brak pliku, a ścieżka zaczyna się od `C:/Program Files/Git/opt/...` | Git Bash (MSYS) przepisuje argumenty zaczynające się od `/` na ścieżki Windows. | Poprzedź polecenie `MSYS_NO_PATHCONV=1`. |
| Build zgłasza „SDK location not found” | Brak `android/local.properties` albo zła ścieżka `sdk.dir`. | Utwórz plik zgodnie z sekcją „Wymagania” i wskaż katalog SDK z Android Studio. |
| `adb-reverse.ps1`: „Nie znaleziono adb.exe” | SDK nie leży w `%LOCALAPPDATA%\Android\Sdk`, a `ANDROID_HOME` nie jest ustawione. | Ustaw `ANDROID_HOME` na katalog SDK (np. `$env:ANDROID_HOME = 'D:\<katalog SDK>'`). |
| `adb-reverse.ps1`: „adb reverse tcp:… nie powiodło się” | Emulator nie działa albo nie jest jeszcze widoczny dla adb. | Uruchom emulator, poczekaj na `adb devices`, uruchom skrypt ponownie. |

## Ograniczenia demo

- **Logowanie hasłem w aplikacji to kompromis tylko dla demo debug.** Aplikacja widzi hasło użytkownika i wysyła je do Keycloaka (Resource Owner Password Credentials grant). RFC 8252 odradza ten przepływ w aplikacjach natywnych, a OAuth 2.1 go usuwa. Nie działa przy nim SSO z przeglądarką, 2FA ani zewnętrzni dostawcy tożsamości. Wersja produkcyjna powinna wrócić do logowania w przeglądarce (Custom Tab, Authorization Code + PKCE); zobacz poprawkę do ADR-002 w `.maister/tasks/development/2026-11-17-android-compose-demo-app/analysis/research-context/decision-log.md`.
- **Sesja offline.** Aplikacja loguje się ze scope `offline_access`, więc limity SSO (Session Idle 30 min, Session Max 10 h) jej nie dotyczą. Przy ustawieniach domyślnych realmu sesja wygasa dopiero po 30 dniach bez odświeżenia tokenu (Offline Session Idle) i nie ma maksymalnego czasu życia (Offline Session Max wyłączone). Odświeżenie następuje przy korzystaniu z aplikacji i przy sprawdzaniu sesji przed pokazaniem powiadomienia. Wygaśnięcie access tokenu (5 min) jest niewidoczne, bo aplikacja odświeża go zawczasu. Gdy sesja offline wygaśnie albo zostanie unieważniona, aplikacja prosi o ponowne logowanie z banerem „Sesja wygasła…”. Powiadomienia same odnawiają sesję, więc na produkcji warto włączyć Offline Session Max (zobacz „Czas życia sesji offline” i „Zgubione urządzenie” w sekcji „Konfiguracja Keycloaka”). Wylogowanie w aplikacji, a także zakończenie sesji po odrzuceniu jej przez backend (401), wysyła do Keycloaka żądanie unieważnienia sesji offline. To jedna próba bez ponawiania: jeśli Keycloak jest wtedy nieosiągalny, aplikacja usuwa tokeny lokalnie, a sesja zostaje na serwerze do wygaśnięcia (można ją usunąć w konsoli administracyjnej). Zmiana czasów sesji realmu nie wchodzi w zakres demo.
- Wydanie release jest instalowane ręcznie z APK. Nie ma R8, sklepu ani automatycznego wydawania.
- Ruch bez TLS (cleartext) jest dozwolony tylko w wariancie debug i tylko dla `localhost` / `127.0.0.1` (`src/debug/res/xml/network_security_config.xml`).
- Wariant debug działa tylko przez tunel `adb reverse` (emulator albo telefon po USB). Telefon połączony samym Wi-Fi nie jest obsługiwany.
- Backend nie filtruje danych po użytkowniku, więc każdy użytkownik realmu widzi wszystkie mieszkania. Wystarcza to dla demo jednoosobowego, ale blokuje szerszą dystrybucję.
- Zakres funkcji odpowiada widokom web v2 (`/protected/v2`). Poza zakresem są: usuwanie osób, lista wszystkich wpłat (bez podziału na miesiące) i praca offline.
- Tylko jasny motyw. Aplikacja ignoruje systemowy tryb ciemny.
- Na tabletach aplikacja używa układu telefonu: treść jest wyśrodkowana i ma najwyżej 840 dp szerokości.
- Sprawdzone na emulatorze API 36; API 37 nie zostało jeszcze sprawdzone.

## Licencje czcionek

Aplikacja zawiera czcionki Sora i Public Sans (`app/src/main/res/font`). Obie są na licencji SIL Open Font License 1.1. Teksty licencji są w `licenses/OFL-Sora.txt` i `licenses/OFL-PublicSans.txt`.
