# Maszyna stanów rezerwacji

Dokument określa oczekiwane reguły biznesowe dla statusu rezerwacji. Utworzenie rezerwacji jest osobną operacją: nowa rezerwacja zawsze zaczyna w stanie `PENDING`.

## Stany

| Stan | Znaczenie | Końcowy |
|---|---|---|
| `PENDING` | Oczekuje na potwierdzenie | Nie |
| `CONFIRMED` | Potwierdzona | Nie |
| `CANCELED` | Anulowana | Tak |
| `COMPLETED` | Zrealizowana | Tak |

## Operacje

- **Potwierdź** — administrator potwierdza oczekującą rezerwację.
- **Anuluj** — użytkownik lub administrator anuluje oczekującą albo potwierdzoną rezerwację.
- **Zrealizuj** — po spotkaniu użytkownik może potwierdzić jego odbycie albo system może oznaczyć potwierdzoną rezerwację jako zrealizowaną po upływie `endTime`.

## Tablica przejść

W komórkach podano wynikową operację i nowy stan. `Niedozwolone` oznacza, że operacja ma zostać odrzucona, a stan oraz dane rezerwacji pozostają bez zmian.

| Stan bieżący | Potwierdź | Anuluj | Zrealizuj |
|---|---|---|---|
| `PENDING` | Dozwolone → `CONFIRMED` | Dozwolone → `CANCELED` | Niedozwolone |
| `CONFIRMED` | Niedozwolone | Dozwolone → `CANCELED` | Dozwolone → `COMPLETED` |
| `CANCELED` | Niedozwolone | Niedozwolone | Niedozwolone |
| `COMPLETED` | Niedozwolone | Niedozwolone | Niedozwolone |

Utworzenie rezerwacji bez stanu bieżącego jest dozwolone i ustawia `PENDING`. Nie należy tworzyć rezerwacji bezpośrednio w innym stanie.

## Endpointy

| Operacja | Żądanie |
|---|---|
| Utworzenie | `POST /reservations/reserve/{spaceId}` |
| Potwierdzenie | `POST /reservations/{id}/confirm` |
| Anulowanie | `POST /reservations/{id}/cancel` |
| Realizacja | `POST /reservations/{id}/complete` |

Udane przejście zwraca `200 OK` i zaktualizowaną rezerwację. Nieistniejące ID zwraca `404 Not Found`, a niedozwolone przejście `409 Conflict`; w obu przypadkach stan pozostaje bez zmian. Endpoint realizacji jest jawnym potwierdzeniem zakończenia spotkania. Automatyczna realizacja po `endTime` wymaga osobnego mechanizmu uruchamiającego tę operację.

## Dozwolone przejścia — przypadki testowe

| ID | Stan początkowy | Operacja | Oczekiwany rezultat |
|---|---|---|---|
| AL-01 | Brak rezerwacji | Utworzenie poprawnej rezerwacji | Rezerwacja zostaje utworzona ze statusem `PENDING`. |
| AL-02 | `PENDING` | Potwierdź | Operacja zaakceptowana; status zmienia się na `CONFIRMED`. |
| AL-03 | `PENDING` | Anuluj | Operacja zaakceptowana; status zmienia się na `CANCELED`. |
| AL-04 | `CONFIRMED` | Anuluj | Operacja zaakceptowana; status zmienia się na `CANCELED`. |
| AL-05 | `CONFIRMED`, użytkownik potwierdził odbycie spotkania lub `endTime` minął | Zrealizuj | Operacja zaakceptowana; status zmienia się na `COMPLETED`. |

## Niedozwolone przejścia — przypadki testowe

Każda odrzucona operacja ma pozostawić status i pozostałe dane rezerwacji niezmienione oraz zwrócić `409 Conflict` z czytelnym komunikatem o niedozwolonym przejściu.

| Klasa | ID | Stan początkowy | Niedozwolona operacja | Oczekiwany rezultat |
|---|---|---|---|---|
| Brak wymaganej ścieżki | N-01 | `PENDING` | Zrealizuj | Odrzucenie; status pozostaje `PENDING`. |
| Powtórzenie operacji | N-02 | `CONFIRMED` | Potwierdź ponownie | Odrzucenie; status pozostaje `CONFIRMED`. |
| Stan końcowy `CANCELED` | N-03 | `CANCELED` | Potwierdź | Odrzucenie; status pozostaje `CANCELED`. |
| Stan końcowy `CANCELED` | N-04 | `CANCELED` | Anuluj ponownie | Odrzucenie; status pozostaje `CANCELED`. |
| Stan końcowy `CANCELED` | N-05 | `CANCELED` | Zrealizuj | Odrzucenie; status pozostaje `CANCELED`. |
| Stan końcowy `COMPLETED` | N-06 | `COMPLETED` | Potwierdź | Odrzucenie; status pozostaje `COMPLETED`. |
| Stan końcowy `COMPLETED` | N-07 | `COMPLETED` | Anuluj | Odrzucenie; status pozostaje `COMPLETED`. |
| Stan końcowy `COMPLETED` | N-08 | `COMPLETED` | Zrealizuj ponownie | Odrzucenie; status pozostaje `COMPLETED`. |

W testach negatywnych należy dodatkowo porównać dane rezerwacji przed i po operacji, aby upewnić się, że nie zmieniły się termin ani przypisana przestrzeń.

## Scenariusze wieloetapowe

### SC-01: Potwierdzenie i realizacja

1. Utwórz poprawną rezerwację; oczekiwany status: `PENDING`.
2. Administrator potwierdza rezerwację; oczekiwany status: `CONFIRMED`.
3. Po upływie `endTime` system realizuje rezerwację; oczekiwany status: `COMPLETED`.
4. Spróbuj anulować rezerwację; operacja zostaje odrzucona, a status nadal wynosi `COMPLETED`.

### SC-02: Anulowanie oczekującej rezerwacji

1. Utwórz poprawną rezerwację; oczekiwany status: `PENDING`.
2. Użytkownik anuluje rezerwację; oczekiwany status: `CANCELED`.
3. Spróbuj potwierdzić rezerwację; operacja zostaje odrzucona, a status nadal wynosi `CANCELED`.
4. Spróbuj zrealizować rezerwację; operacja zostaje odrzucona, a status nadal wynosi `CANCELED`.

### SC-03: Anulowanie po potwierdzeniu

1. Utwórz poprawną rezerwację; oczekiwany status: `PENDING`.
2. Administrator potwierdza rezerwację; oczekiwany status: `CONFIRMED`.
3. Użytkownik anuluje rezerwację przed jej zakończeniem; oczekiwany status: `CANCELED`.
4. Spróbuj ponownie ją anulować; operacja zostaje odrzucona, a status nadal wynosi `CANCELED`.

## Uwagi implementacyjne

Status powinien być zmieniany wyłącznie przez operacje przestrzegające powyższej tablicy. Zwykła edycja terminu rezerwacji nie może umożliwiać ominięcia reguł przejść. Model zawiera statusy, ale dedykowane operacje przejścia powinny egzekwować te reguły w warstwie serwisowej.
