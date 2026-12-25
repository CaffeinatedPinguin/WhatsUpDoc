# 0001. Monitor konfigurowany wyłącznie plikiem

Data: 2026-12-25. Status: przyjęta.

## Kontekst

Potrzebny jest monitoring adresów, portów i zadań z jedną publiczną stroną statusu, który da się
utrzymać w jedną osobę. Konta, role, edycja w przeglądarce i praca na wielu węzłach kosztują więcej
kodu niż samo sprawdzanie.

## Decyzja

- Cała konfiguracja jest w pliku YAML w gicie; zmiana wchodzi po restarcie. Bez logowania i bez
  edycji przez API. Zapis (heartbeaty, pauzy, paczki z innych instancji) wymaga tokenu z pliku.
- Jedyny stan spoza pliku to pauza zlecona przez API (prace techniczne na jeden check albo całość):
  trwa minuty lub godziny, więc nie powinna wymagać commita i restartu. Zapisana w bazie, żeby
  przetrwała restart; stałe okna serwisowe nadal są w pliku.
- Historia na stronie w zakresach od dnia do roku, z liczników godzinowych i dziennych.
- Jedna instancja backendu na bazę: bez lidera, kolejki i ról.
- PostgreSQL przez Spring Data JDBC, bez natywnego SQL. Baza trzyma tylko pomiary.
- Sprawdzenia: HTTP(S), porty TCP, heartbeaty po HTTP. Próg kolejnych błędów, ostrzeżenie o
  certyfikacie, okna serwisowe.
- Powiadomienia przez port `NotificationChannel`; pierwsza implementacja to Pushover. Kolejny kanał to
  nowa klasa i nowy `type`.
- Synchronizacja tylko w jedną stronę: instancja wysyła własne checki, odbiorca rozpoznaje ją po
  tokenie. O awarii checka powiadamia instancja, która go sprawdza; odbiorca tylko o ciszy źródła.
- Strona pokazuje wszystko: nazwy, adresy, porty i komunikaty. Ograniczanie dostępu należy do sieci i
  reverse proxy.
- Dwa obrazy: backend (Java 25, Spring Boot) i frontend (React, Vite) na nginx przekazującym `/api`.

## Odrzucone

- Konta, sesje, OIDC, przestrzenie i audyt.
- Przeładowanie konfiguracji w locie i pobieranie jej z gita przez aplikację.
- Surowe gniazdo TCP dla pingów: HTTP daje TLS z reverse proxy i gotowe narzędzia.

## Później

Webhook i kolejne kanały, sprawdzanie treści odpowiedzi, metryki Prometheus, odznaki SVG, schemat
JSON konfiguracji, ręczne wpisy o incydentach.
